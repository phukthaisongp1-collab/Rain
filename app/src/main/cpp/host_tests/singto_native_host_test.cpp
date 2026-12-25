#include "../singto_native.cpp"

#include <cassert>
#include <cstdint>
#include <iostream>
#include <vector>

namespace {

void appendInt32(std::vector<uint8_t>& bytes, int32_t value) {
    const uint32_t raw = static_cast<uint32_t>(value);
    bytes.push_back(static_cast<uint8_t>((raw >> 24U) & 0xFFU));
    bytes.push_back(static_cast<uint8_t>((raw >> 16U) & 0xFFU));
    bytes.push_back(static_cast<uint8_t>((raw >> 8U) & 0xFFU));
    bytes.push_back(static_cast<uint8_t>(raw & 0xFFU));
}

std::vector<uint8_t> header(int32_t width, int32_t height, int32_t commandCount) {
    std::vector<uint8_t> bytes;
    bytes.reserve(12U);
    appendInt32(bytes, width);
    appendInt32(bytes, height);
    appendInt32(bytes, commandCount);
    return bytes;
}

void appendRect(
    std::vector<uint8_t>& bytes,
    int32_t left,
    int32_t top,
    int32_t right,
    int32_t bottom
) {
    appendInt32(bytes, left);
    appendInt32(bytes, top);
    appendInt32(bytes, right);
    appendInt32(bytes, bottom);
}

void appendColor(
    std::vector<uint8_t>& bytes,
    int32_t red,
    int32_t green,
    int32_t blue,
    int32_t alpha
) {
    appendInt32(bytes, red);
    appendInt32(bytes, green);
    appendInt32(bytes, blue);
    appendInt32(bytes, alpha);
}

bool validate(
    const std::vector<uint8_t>& payload,
    int32_t* width,
    int32_t* height,
    int32_t* commandCount
) {
    return validateCommands(
        payload.data(),
        payload.size(),
        width,
        height,
        commandCount
    );
}

std::vector<uint8_t> render(const std::vector<uint8_t>& payload) {
    int32_t width = 0;
    int32_t height = 0;
    int32_t commandCount = 0;
    assert(validate(payload, &width, &height, &commandCount));

    const size_t frameBytes =
        static_cast<size_t>(width) * static_cast<size_t>(height) * 4U;
    std::vector<uint8_t> pixels(frameBytes, 0U);
    assert(renderCommands(
        payload.data(),
        payload.size(),
        width,
        height,
        commandCount,
        pixels.data()
    ));
    return pixels;
}

void testSolidRectangleProducesExactPremultipliedPixels() {
    std::vector<uint8_t> payload = header(2, 1, 1);
    appendInt32(payload, 1);
    appendRect(payload, 0, 0, 1, 1);
    appendColor(payload, 12, 34, 56, 255);

    const std::vector<uint8_t> pixels = render(payload);
    const std::vector<uint8_t> expected = {
        12U, 34U, 56U, 255U,
        0U, 0U, 0U, 0U
    };
    assert(pixels == expected);
}

void testClipAndAlphaComposition() {
    std::vector<uint8_t> payload = header(2, 1, 4);

    appendInt32(payload, 1);
    appendRect(payload, 0, 0, 2, 1);
    appendColor(payload, 0, 0, 255, 255);

    appendInt32(payload, 2);
    appendRect(payload, 1, 0, 2, 1);

    appendInt32(payload, 1);
    appendRect(payload, 0, 0, 2, 1);
    appendColor(payload, 255, 0, 0, 128);

    appendInt32(payload, 3);

    const std::vector<uint8_t> pixels = render(payload);
    const std::vector<uint8_t> expected = {
        0U, 0U, 255U, 255U,
        128U, 0U, 127U, 255U
    };
    assert(pixels == expected);
}

void testMalformedDisplayListsAreRejected() {
    int32_t width = 0;
    int32_t height = 0;
    int32_t commandCount = 0;

    assert(!validate(std::vector<uint8_t>{0U, 0U, 0U}, &width, &height, &commandCount));
    assert(!validate(header(0, 1, 0), &width, &height, &commandCount));
    assert(!validate(header(4096, 4096, 0), &width, &height, &commandCount));
    assert(!validate(header(1, 1, 257), &width, &height, &commandCount));

    std::vector<uint8_t> unknownCommand = header(1, 1, 1);
    appendInt32(unknownCommand, 99);
    assert(!validate(unknownCommand, &width, &height, &commandCount));

    std::vector<uint8_t> invertedRect = header(1, 1, 1);
    appendInt32(invertedRect, 1);
    appendRect(invertedRect, 2, 0, 1, 1);
    appendColor(invertedRect, 255, 0, 0, 255);
    assert(!validate(invertedRect, &width, &height, &commandCount));

    std::vector<uint8_t> invalidColor = header(1, 1, 1);
    appendInt32(invalidColor, 1);
    appendRect(invalidColor, 0, 0, 1, 1);
    appendColor(invalidColor, 256, 0, 0, 255);
    assert(!validate(invalidColor, &width, &height, &commandCount));

    std::vector<uint8_t> trailingBytes = header(1, 1, 0);
    trailingBytes.push_back(0U);
    assert(!validate(trailingBytes, &width, &height, &commandCount));

    std::vector<uint8_t> truncatedCommand = header(1, 1, 1);
    appendInt32(truncatedCommand, 1);
    assert(!validate(truncatedCommand, &width, &height, &commandCount));
}

void testMaximumCommandCountIsAccepted() {
    std::vector<uint8_t> payload = header(1, 1, 256);
    for (int32_t index = 0; index < 256; ++index) {
        appendInt32(payload, 3);
    }

    const std::vector<uint8_t> pixels = render(payload);
    assert(pixels == std::vector<uint8_t>({0U, 0U, 0U, 0U}));
}

void testMaximumFrameSizeIsAcceptedWithoutOutOfBoundsWrites() {
    std::vector<uint8_t> payload = header(4096, 2048, 2);
    appendInt32(payload, 1);
    appendRect(payload, 0, 0, 4096, 2048);
    appendColor(payload, 20, 40, 60, 255);
    appendInt32(payload, 1);
    appendRect(payload, 0, 0, 4096, 2048);
    appendColor(payload, 100, 120, 140, 128);

    int32_t width = 0;
    int32_t height = 0;
    int32_t commandCount = 0;
    assert(validate(payload, &width, &height, &commandCount));

    const size_t frameBytes =
        static_cast<size_t>(width) * static_cast<size_t>(height) * 4U;
    assert(frameBytes == 32U * 1024U * 1024U);

    std::vector<uint8_t> pixels(frameBytes, 0U);
    assert(renderCommands(
        payload.data(),
        payload.size(),
        width,
        height,
        commandCount,
        pixels.data()
    ));
    const std::vector<uint8_t> expected = {60U, 80U, 100U, 255U};
    assert(std::equal(expected.begin(), expected.end(), pixels.begin()));
    assert(std::equal(expected.begin(), expected.end(), pixels.end() - 4));
}

}  // namespace

int main() {
    testSolidRectangleProducesExactPremultipliedPixels();
    testClipAndAlphaComposition();
    testMalformedDisplayListsAreRejected();
    testMaximumCommandCountIsAccepted();
    testMaximumFrameSizeIsAcceptedWithoutOutOfBoundsWrites();

    std::cout << "SINGTO native host tests: 5/5 passed\n";
    return 0;
}
