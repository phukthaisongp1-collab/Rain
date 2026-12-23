#include <jni.h>

#include <algorithm>
#include <cstddef>
#include <cstdint>
#include <new>
#include <vector>

namespace {

constexpr std::size_t kHeaderBytes = 12;
constexpr std::size_t kMaxPayloadBytes = 64U * 1024U;
constexpr std::uint32_t kMaxCommands = 256U;
constexpr std::int32_t kMaxDimension = 4096;
constexpr std::uint64_t kMaxFrameBytes = 32ULL * 1024ULL * 1024ULL;
constexpr std::int32_t kBytesPerPixel = 4;
constexpr std::int32_t kCommandFillRect = 1;
constexpr std::int32_t kCommandSetClip = 2;
constexpr std::int32_t kCommandClearClip = 3;

struct Rect {
    std::int32_t left;
    std::int32_t top;
    std::int32_t right;
    std::int32_t bottom;
};

class Reader {
public:
    Reader(const std::uint8_t* bytes, std::size_t length) : bytes_(bytes), length_(length) {}

    bool readInt32(std::int32_t* result) {
        if (result == nullptr || offset_ > length_ || length_ - offset_ < 4U) {
            return false;
        }
        const std::uint32_t value =
            (static_cast<std::uint32_t>(bytes_[offset_]) << 24U) |
            (static_cast<std::uint32_t>(bytes_[offset_ + 1U]) << 16U) |
            (static_cast<std::uint32_t>(bytes_[offset_ + 2U]) << 8U) |
            static_cast<std::uint32_t>(bytes_[offset_ + 3U]);
        offset_ += 4U;
        const std::int64_t signed_value = value <= 0x7fffffffU
            ? static_cast<std::int64_t>(value)
            : static_cast<std::int64_t>(value) - 0x100000000LL;
        *result = static_cast<std::int32_t>(signed_value);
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
    const std::uint8_t* bytes_;
    std::size_t length_;
    std::size_t offset_ = 0U;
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

Rect intersect(const Rect& first, const Rect& second) {
    Rect result{
        std::max(first.left, second.left),
        std::max(first.top, second.top),
        std::min(first.right, second.right),
        std::min(first.bottom, second.bottom)
    };
    if (result.right < result.left) result.right = result.left;
    if (result.bottom < result.top) result.bottom = result.top;
    return result;
}

std::uint8_t premultiply(std::int32_t channel, std::int32_t alpha) {
    return static_cast<std::uint8_t>((channel * alpha + 127) / 255);
}

std::uint8_t composite(
    std::uint8_t source,
    std::uint8_t destination,
    std::int32_t inverse_source_alpha
) {
    const std::int32_t value =
        (static_cast<std::int32_t>(source) * 255 +
         static_cast<std::int32_t>(destination) * inverse_source_alpha + 127) / 255;
    return static_cast<std::uint8_t>(value);
}

void fillRect(
    std::vector<std::uint8_t>* pixels,
    std::int32_t width,
    std::int32_t height,
    const Rect& requested,
    const Rect& clip,
    const std::int32_t red,
    const std::int32_t green,
    const std::int32_t blue,
    const std::int32_t alpha
) {
    const Rect surface{0, 0, width, height};
    const Rect bounds = intersect(intersect(requested, clip), surface);
    if (bounds.left >= bounds.right || bounds.top >= bounds.bottom || alpha == 0) {
        return;
    }

    const std::uint8_t source_red = premultiply(red, alpha);
    const std::uint8_t source_green = premultiply(green, alpha);
    const std::uint8_t source_blue = premultiply(blue, alpha);
    const std::int32_t inverse_alpha = 255 - alpha;
    const std::size_t stride = static_cast<std::size_t>(width) * 4U;

    for (std::int32_t y = bounds.top; y < bounds.bottom; ++y) {
        std::size_t offset = static_cast<std::size_t>(y) * stride +
            static_cast<std::size_t>(bounds.left) * 4U;
        for (std::int32_t x = bounds.left; x < bounds.right; ++x) {
            if (alpha == 255) {
                (*pixels)[offset] = source_red;
                (*pixels)[offset + 1U] = source_green;
                (*pixels)[offset + 2U] = source_blue;
                (*pixels)[offset + 3U] = 255U;
            } else {
                (*pixels)[offset] = composite(source_red, (*pixels)[offset], inverse_alpha);
                (*pixels)[offset + 1U] = composite(source_green, (*pixels)[offset + 1U], inverse_alpha);
                (*pixels)[offset + 2U] = composite(source_blue, (*pixels)[offset + 2U], inverse_alpha);
                (*pixels)[offset + 3U] = composite(
                    static_cast<std::uint8_t>(alpha),
                    (*pixels)[offset + 3U],
                    inverse_alpha
                );
            }
            offset += static_cast<std::size_t>(kBytesPerPixel);
        }
    }
}

bool readColor(Reader* reader, std::int32_t* red, std::int32_t* green,
               std::int32_t* blue, std::int32_t* alpha) {
    return reader->readInt32(red) && reader->readInt32(green) &&
        reader->readInt32(blue) && reader->readInt32(alpha) &&
        *red >= 0 && *red <= 255 &&
        *green >= 0 && *green <= 255 &&
        *blue >= 0 && *blue <= 255 &&
        *alpha >= 0 && *alpha <= 255;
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
        static_cast<std::size_t>(payload_length) > kMaxPayloadBytes) {
        throwIllegalArgument(env, "Invalid SINGTO payload length");
        return nullptr;
    }

    try {
        std::vector<std::uint8_t> input(static_cast<std::size_t>(payload_length));
        env->GetByteArrayRegion(
            payload,
            0,
            payload_length,
            reinterpret_cast<jbyte*>(input.data())
        );
        if (env->ExceptionCheck()) return nullptr;

        Reader reader(input.data(), input.size());
        std::int32_t width = 0;
        std::int32_t height = 0;
        std::int32_t command_count_signed = 0;
        if (!reader.readInt32(&width) ||
            !reader.readInt32(&height) ||
            !reader.readInt32(&command_count_signed)) {
            throwIllegalArgument(env, "Truncated SINGTO frame header");
            return nullptr;
        }
        if (width < 1 || width > kMaxDimension ||
            height < 1 || height > kMaxDimension) {
            throwIllegalArgument(env, "SINGTO frame dimensions are outside the supported range");
            return nullptr;
        }
        const std::uint64_t frame_bytes =
            static_cast<std::uint64_t>(width) *
            static_cast<std::uint64_t>(height) * 4ULL;
        if (frame_bytes == 0ULL || frame_bytes > kMaxFrameBytes) {
            throwIllegalArgument(env, "SINGTO frame exceeds the 32 MiB limit");
            return nullptr;
        }
        if (command_count_signed < 0 ||
            static_cast<std::uint32_t>(command_count_signed) > kMaxCommands) {
            throwIllegalArgument(env, "SINGTO display list exceeds the command limit");
            return nullptr;
        }

        std::vector<std::uint8_t> pixels(static_cast<std::size_t>(frame_bytes), 0U);
        const Rect surface{0, 0, width, height};
        Rect active_clip = surface;

        for (std::int32_t index = 0; index < command_count_signed; ++index) {
            std::int32_t command_type = 0;
            if (!reader.readInt32(&command_type)) {
                throwIllegalArgument(env, "Truncated SINGTO command");
                return nullptr;
            }

            if (command_type == kCommandFillRect) {
                Rect rect{};
                std::int32_t red = 0;
                std::int32_t green = 0;
                std::int32_t blue = 0;
                std::int32_t alpha = 0;
                if (!reader.readRect(&rect) ||
                    !readColor(&reader, &red, &green, &blue, &alpha)) {
                    throwIllegalArgument(env, "Invalid SINGTO fill-rectangle command");
                    return nullptr;
                }
                fillRect(&pixels, width, height, rect, active_clip, red, green, blue, alpha);
            } else if (command_type == kCommandSetClip) {
                Rect rect{};
                if (!reader.readRect(&rect)) {
                    throwIllegalArgument(env, "Invalid SINGTO clip command");
                    return nullptr;
                }
                active_clip = intersect(surface, rect);
            } else if (command_type == kCommandClearClip) {
                active_clip = surface;
            } else {
                throwIllegalArgument(env, "Unknown SINGTO display-list command");
                return nullptr;
            }
        }

        if (reader.hasRemaining()) {
            throwIllegalArgument(env, "Trailing bytes in SINGTO display list");
            return nullptr;
        }

        jbyteArray result = env->NewByteArray(static_cast<jsize>(frame_bytes));
        if (result == nullptr) return nullptr;
        env->SetByteArrayRegion(
            result,
            0,
            static_cast<jsize>(frame_bytes),
            reinterpret_cast<const jbyte*>(pixels.data())
        );
        return env->ExceptionCheck() ? nullptr : result;
    } catch (const std::bad_alloc&) {
        throwJavaException(env, "java/lang/OutOfMemoryError", "SINGTO native frame allocation failed");
        return nullptr;
    } catch (...) {
        throwJavaException(env, "java/lang/IllegalStateException", "Unexpected SINGTO native rendering failure");
        return nullptr;
    }
}
