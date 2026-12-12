#include "openpiano_engine_selftest.h"

#include <atomic>
#include <memory>
#include <string>
#include <thread>

#include "Engine.h"
#include "LockFreeQueue.h"

namespace {

constexpr uint32_t kSelfTestCapacity = 8;
constexpr int kLoadTestItems = 100000;

const char* failure(const std::string& message) {
    thread_local std::string stored;
    stored = message;
    return stored.c_str();
}

} // namespace

extern "C" {

const char* openpiano_selftest_queue_fifo_order(void) {
    openpiano::LockFreeQueue<int32_t, kSelfTestCapacity> queue;
    for (int32_t i = 0; i < static_cast<int32_t>(kSelfTestCapacity); ++i) {
        if (!queue.push(i)) {
            return failure("push rejected item " + std::to_string(i));
        }
    }
    for (int32_t i = 0; i < static_cast<int32_t>(kSelfTestCapacity); ++i) {
        int32_t value = -1;
        if (!queue.pop(value)) {
            return failure("pop failed at index " + std::to_string(i));
        }
        if (value != i) {
            return failure("expected " + std::to_string(i) + " got " + std::to_string(value));
        }
    }
    int32_t drained = -1;
    if (queue.pop(drained)) {
        return failure("pop succeeded on an empty queue");
    }
    return nullptr;
}

const char* openpiano_selftest_queue_drop_when_full(void) {
    openpiano::LockFreeQueue<int32_t, kSelfTestCapacity> queue;
    for (int32_t i = 0; i < static_cast<int32_t>(kSelfTestCapacity); ++i) {
        if (!queue.push(i)) {
            return failure("push rejected item " + std::to_string(i));
        }
    }
    if (queue.push(static_cast<int32_t>(kSelfTestCapacity))) {
        return failure("push succeeded past capacity");
    }
    if (queue.droppedCount() != 1) {
        return failure("dropped counter is " + std::to_string(queue.droppedCount()));
    }
    int32_t value = -1;
    if (!queue.pop(value) || value != 0) {
        return failure("the oldest item was not preserved");
    }
    return nullptr;
}

const char* openpiano_selftest_queue_no_drop_under_load(void) {
    auto queue = std::make_unique<openpiano::LockFreeQueue<int32_t, openpiano::kQueueCapacity>>();
    std::atomic<int32_t> consumed{0};
    std::atomic<bool> rejected{false};

    // Waiting for the consumer to fall behind by less than a capacity keeps every push accepted,
    // so a non-zero dropped counter means the queue lost an item rather than the producer racing.
    std::thread producer([&] {
        for (int32_t i = 0; i < kLoadTestItems; ++i) {
            while (i - consumed.load(std::memory_order_acquire) >=
                   static_cast<int32_t>(openpiano::kQueueCapacity)) {
                std::this_thread::yield();
            }
            if (!queue->push(i)) {
                rejected.store(true, std::memory_order_release);
                return;
            }
        }
    });

    std::string error;
    int32_t expected = 0;
    while (expected < kLoadTestItems && !rejected.load(std::memory_order_acquire)) {
        int32_t value = -1;
        if (!queue->pop(value)) {
            std::this_thread::yield();
            continue;
        }
        if (value != expected && error.empty()) {
            error = "expected " + std::to_string(expected) + " got " + std::to_string(value);
        }
        ++expected;
        consumed.store(expected, std::memory_order_release);
    }
    producer.join();

    if (rejected.load(std::memory_order_acquire)) {
        return failure("push rejected while the queue had room");
    }
    if (!error.empty()) {
        return failure(error);
    }
    if (expected != kLoadTestItems) {
        return failure("consumed only " + std::to_string(expected) + " items");
    }
    if (queue->droppedCount() != 0) {
        return failure("dropped " + std::to_string(queue->droppedCount()) + " under load");
    }
    return nullptr;
}

} // extern "C"
