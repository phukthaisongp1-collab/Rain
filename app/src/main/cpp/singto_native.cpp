#include <jni.h>

#include <stddef.h>
#include <string.h>
#include <stdint.h>
#include <stdlib.h>
#include <string.h>

namespace {

constexpr size_t kHeaderBytes = 12U;
constexpr size_t kMaxPayloadBytes = 64U * 1024U;
constexpr uint32_t kMaxCommands = 256U;
constexpr int32_t kMaxDimension = 4096;
constexpr uint64_t kMaxFrameBytes = 32ULL * 1024ULL * 1024ULL;
constexpr int32_t kBytesPerPixel = 4;
constexpr int32_t kCommandFillRect = 1;
constexpr int32_t kCommandSetClip = 2;
constexpr int32_t kCommandClearClip = 3;

struct Rect {
    int32_t left;
    int32_t top;
    int32_t right;
    int32_t bottom;
};

class ScopedBuffer {
public:
    explicit ScopedBuffer(size_t size) : data_(static_cast<uint8_t*>(malloc(size))) {}
    ~ScopedBuffer() { free(data_); }

    ScopedBuffer(const ScopedBuffer&) = delete;
    ScopedBuffer& operator=(const ScopedBuffer&) = delete;

    uint8_t* data() const { return data_; }
    bool valid() const { return data_ != nullptr; }

private:
    uint8_t* data_;
};

class Reader {
public:
    Reader(const uint8_t* bytes, size_t length) : bytes_(bytes), length_(length) {}

    bool readInt32(int32_t* result) {
        if (result == nullptr || offset_ > length_ || length_ - offset_ < 4U) {
            return false;
        }
        const uint32_t value =
            (static_cast<uint32_t>(bytes_[offset_]) << 24U) |
            (static_cast<uint32_t>(bytes_[offset_ + 1U]) << 16U) |
            (static_cast<uint32_t>(bytes_[offset_ + 2U]) << 8U) |
            static_cast<uint32_t>(bytes_[offset_ + 3U]);
        offset_ += 4U;
        const int64_t signed_value = value <= 0x7fffffffU
            ? static_cast<int64_t>(value)
            : static_cast<int64_t>(value) - 0x100000000LL;
        *result = static_cast<int32_t>(signed_value);
        return true;
    }

    bool readRect(Rect* rect) {
        if (rect == nullptr ||
            !readInt32(&rect->left) ||
            !readInt32(&rect->top) ||
            !readInt32(&rect->right) ||
            !readInt32(&rect->bottom)) {
            return false;
        }
        return rect->right >= rect->left && rect->bottom >= rect->top;
    }

    bool hasRemaining() const { return offset_ != length_; }

private:
    const uint8_t* bytes_;
    size_t length_;
    size_t offset_ = 0U;
};

void throwJavaException(JNIEnv* env, const char* class_name, const char* message) {
    jclass exception_class = env->FindClass(class_name);
    if (exception_class != nullptr) {
        env->ThrowNew(exception_class, message);
    }
}

void throwIllegalArgument(JNIEnv* env, const char* message) {
    throwJavaException(env, "java/lang/IllegalArgumentException", message);
}

bool readHeader(Reader* reader, int32_t* width, int32_t* height, int32_t* command_count) {
    return reader->readInt32(width) &&
        reader->readInt32(height) &&
        reader->readInt32(command_count) &&
        *width >= 1 && *width <= kMaxDimension &&
        *height >= 1 && *height <= kMaxDimension &&
        *command_count >= 0 &&
        static_cast<uint32_t>(*command_count) <= kMaxCommands;
}

bool readColor(Reader* reader, int32_t* red, int32_t* green,
               int32_t* blue, int32_t* alpha) {
    return reader->readInt32(red) && reader->readInt32(green) &&
        reader->readInt32(blue) && reader->readInt32(alpha) &&
        *red >= 0 && *red <= 255 &&
        *green >= 0 && *green <= 255 &&
        *blue >= 0 && *blue <= 255 &&
        *alpha >= 0 && *alpha <= 255;
}

bool validateCommands(const uint8_t* payload, size_t payload_length,
                      int32_t* width, int32_t* height, int32_t* command_count) {
    Reader reader(payload, payload_length);
    if (!readHeader(&reader, width, height, command_count)) return false;

    const uint64_t frame_bytes =
        static_cast<uint64_t>(*width) * static_cast<uint64_t>(*height) * 4ULL;
    if (frame_bytes == 0ULL || frame_bytes > kMaxFrameBytes) return false;

    for (int32_t index = 0; index < *command_count; ++index) {
        int32_t command_type = 0;
        if (!reader.readInt32(&command_type)) return false;

        if (command_type == kCommandFillRect) {
            Rect rect{};
            int32_t red = 0;
            int32_t green = 0;
            int32_t blue = 0;
            int32_t alpha = 0;
            if (!reader.readRect(&rect) ||
                !readColor(&reader, &red, &green, &blue, &alpha)) return false;
        } else if (command_type == kCommandSetClip) {
            Rect rect{};
            if (!reader.readRect(&rect)) return false;
        } else if (command_type != kCommandClearClip) {
            return false;
        }
    }
    return !reader.hasRemaining();
}

Rect intersect(const Rect& first, const Rect& second) {
    Rect result{
        first.left > second.left ? first.left : second.left,
        first.top > second.top ? first.top : second.top,
        first.right < second.right ? first.right : second.right,
        first.bottom < second.bottom ? first.bottom : second.bottom
    };
    if (result.right < result.left) result.right = result.left;
    if (result.bottom < result.top) result.bottom = result.top;
    return result;
}

uint8_t premultiply(int32_t channel, int32_t alpha) {
    return static_cast<uint8_t>((channel * alpha + 127) / 255);
}

uint8_t composite(uint8_t source, uint8_t destination, int32_t inverse_source_alpha) {
    const int32_t value =
        (static_cast<int32_t>(source) * 255 +
         static_cast<int32_t>(destination) * inverse_source_alpha + 127) / 255;
    return static_cast<uint8_t>(value);
}

void fillRect(
    uint8_t* pixels,
    int32_t width,
    int32_t height,
    const Rect& requested,
    const Rect& clip,
    int32_t red,
    int32_t green,
    int32_t blue,
    int32_t alpha
) {
    const Rect surface{0, 0, width, height};
    const Rect bounds = intersect(intersect(requested, clip), surface);
    if (bounds.left >= bounds.right || bounds.top >= bounds.bottom || alpha == 0) return;

    const uint8_t source_red = premultiply(red, alpha);
    const uint8_t source_green = premultiply(green, alpha);
    const uint8_t source_blue = premultiply(blue, alpha);
    const int32_t inverse_alpha = 255 - alpha;
    const size_t stride = static_cast<size_t>(width) * 4U;

    for (int32_t y = bounds.top; y < bounds.bottom; ++y) {
        size_t offset = static_cast<size_t>(y) * stride +
            static_cast<size_t>(bounds.left) * 4U;
        for (int32_t x = bounds.left; x < bounds.right; ++x) {
            if (alpha == 255) {
                pixels[offset] = source_red;
                pixels[offset + 1U] = source_green;
                pixels[offset + 2U] = source_blue;
                pixels[offset + 3U] = 255U;
            } else {
                pixels[offset] = composite(source_red, pixels[offset], inverse_alpha);
                pixels[offset + 1U] = composite(source_green, pixels[offset + 1U], inverse_alpha);
                pixels[offset + 2U] = composite(source_blue, pixels[offset + 2U], inverse_alpha);
                pixels[offset + 3U] = composite(
                    static_cast<uint8_t>(alpha),
                    pixels[offset + 3U],
                    inverse_alpha
                );
            }
            offset += static_cast<size_t>(kBytesPerPixel);
        }
    }
}

bool renderFullFrameFillSequence(
    const uint8_t* payload,
    size_t payload_length,
    int32_t width,
    int32_t height,
    int32_t command_count,
    uint8_t* pixels
) {
    if (command_count <= 0) return false;

    Reader reader(payload, payload_length);
    int32_t payload_width = 0;
    int32_t payload_height = 0;
    int32_t payload_command_count = 0;
    if (!readHeader(&reader, &payload_width, &payload_height, &payload_command_count) ||
        payload_width != width || payload_height != height ||
        payload_command_count != command_count) {
        return false;
    }

    const Rect full_frame{0, 0, width, height};
    uint8_t final_pixel[kBytesPerPixel] = {0U, 0U, 0U, 0U};
    for (int32_t index = 0; index < command_count; ++index) {
        int32_t command_type = 0;
        Rect rect{};
        int32_t red = 0;
        int32_t green = 0;
        int32_t blue = 0;
        int32_t alpha = 0;
        if (!reader.readInt32(&command_type) || command_type != kCommandFillRect ||
            !reader.readRect(&rect) ||
            rect.left != full_frame.left || rect.top != full_frame.top ||
            rect.right != full_frame.right || rect.bottom != full_frame.bottom ||
            !readColor(&reader, &red, &green, &blue, &alpha)) {
            return false;
        }

        const int32_t inverse_alpha = 255 - alpha;
        final_pixel[0] = composite(premultiply(red, alpha), final_pixel[0], inverse_alpha);
        final_pixel[1] = composite(premultiply(green, alpha), final_pixel[1], inverse_alpha);
        final_pixel[2] = composite(premultiply(blue, alpha), final_pixel[2], inverse_alpha);
        final_pixel[3] = composite(static_cast<uint8_t>(alpha), final_pixel[3], inverse_alpha);
    }
    if (reader.hasRemaining()) return false;

    // Build one bounded scanline and replicate it with the platform's optimized memcpy.
    // This preserves the exact per-pixel source-over result while avoiding a full-frame
    // read/modify/write pass for every full-frame fill command.
    uint8_t row[static_cast<size_t>(kMaxDimension) * kBytesPerPixel];
    const size_t stride = static_cast<size_t>(width) * kBytesPerPixel;
    for (int32_t x = 0; x < width; ++x) {
        memcpy(row + static_cast<size_t>(x) * kBytesPerPixel, final_pixel, kBytesPerPixel);
    }
    for (int32_t y = 0; y < height; ++y) {
        memcpy(pixels + static_cast<size_t>(y) * stride, row, stride);
    }
    return true;
}

bool renderCommands(const uint8_t* payload, size_t payload_length,
                    int32_t width, int32_t height, int32_t command_count,
                    uint8_t* pixels) {
    if (renderFullFrameFillSequence(
            payload, payload_length, width, height, command_count, pixels)) {
        return true;
    }

    Reader reader(payload, payload_length);
    int32_t ignored_width = 0;
    int32_t ignored_height = 0;
    int32_t ignored_count = 0;
    if (!readHeader(&reader, &ignored_width, &ignored_height, &ignored_count)) return false;

    const Rect surface{0, 0, width, height};
    Rect active_clip = surface;

    for (int32_t index = 0; index < command_count; ++index) {
        int32_t command_type = 0;
        if (!reader.readInt32(&command_type)) return false;

        if (command_type == kCommandFillRect) {
            Rect rect{};
            int32_t red = 0;
            int32_t green = 0;
            int32_t blue = 0;
            int32_t alpha = 0;
            if (!reader.readRect(&rect) ||
                !readColor(&reader, &red, &green, &blue, &alpha)) return false;
            fillRect(pixels, width, height, rect, active_clip, red, green, blue, alpha);
        } else if (command_type == kCommandSetClip) {
            Rect rect{};
            if (!reader.readRect(&rect)) return false;
            active_clip = intersect(surface, rect);
        } else if (command_type == kCommandClearClip) {
            active_clip = surface;
        } else {
            return false;
        }
    }
    return !reader.hasRemaining();
}

}  // namespace

extern "C" JNIEXPORT jbyteArray JNICALL
Java_com_rain_browser_engine_renderer_singto_NativeSingtoRuntime_nativeRasterize(
    JNIEnv* env,
    jobject /* receiver */,
    jbyteArray payload
) {
    if (payload == nullptr) {
        throwIllegalArgument(env, "SINGTO payload must not be null");
        return nullptr;
    }

    const jsize payload_length = env->GetArrayLength(payload);
    if (payload_length < static_cast<jsize>(kHeaderBytes) ||
        static_cast<size_t>(payload_length) > kMaxPayloadBytes) {
        throwIllegalArgument(env, "Invalid SINGTO payload length");
        return nullptr;
    }

    ScopedBuffer input(static_cast<size_t>(payload_length));
    if (!input.valid()) {
        throwJavaException(env, "java/lang/OutOfMemoryError", "SINGTO input allocation failed");
        return nullptr;
    }
    env->GetByteArrayRegion(
        payload,
        0,
        payload_length,
        reinterpret_cast<jbyte*>(input.data())
    );
    if (env->ExceptionCheck()) return nullptr;

    int32_t width = 0;
    int32_t height = 0;
    int32_t command_count = 0;
    if (!validateCommands(input.data(), static_cast<size_t>(payload_length),
                          &width, &height, &command_count)) {
        throwIllegalArgument(env, "Malformed or out-of-bounds SINGTO display list");
        return nullptr;
    }

    const uint64_t frame_bytes =
        static_cast<uint64_t>(width) * static_cast<uint64_t>(height) * 4ULL;
    jbyteArray result = env->NewByteArray(static_cast<jsize>(frame_bytes));
    if (result == nullptr) {
        if (!env->ExceptionCheck()) {
            throwJavaException(env, "java/lang/OutOfMemoryError", "SINGTO output frame allocation failed");
        }
        return nullptr;
    }

    jbyte* pixel_bytes = static_cast<jbyte*>(
        env->GetPrimitiveArrayCritical(result, nullptr)
    );
    if (pixel_bytes == nullptr) {
        if (!env->ExceptionCheck()) {
            throwJavaException(env, "java/lang/OutOfMemoryError", "SINGTO output frame access failed");
        }
        return nullptr;
    }

    const bool rendered = renderCommands(
        input.data(),
        static_cast<size_t>(payload_length),
        width,
        height,
        command_count,
        reinterpret_cast<uint8_t*>(pixel_bytes)
    );
    env->ReleasePrimitiveArrayCritical(result, pixel_bytes, 0);

    if (!rendered) {
        throwJavaException(
            env,
            "java/lang/IllegalStateException",
            "Validated SINGTO display list changed during rendering"
        );
        return nullptr;
    }
    return result;
}
