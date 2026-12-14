#include <cassert>
#include <cstdint>
#include <iostream>
#include <random>
#include "../app/src/main/cpp/engine.h"

int main() {
    const int line[] = {1,1,1,1,1};
    std::mt19937 rng(123456u);
    for (int spin = 0; spin < 100000; ++spin) {
        const auto result = spinReels(rng, line, 1, 10);
        assert(result.size() >= 16);
        assert(result[15] >= 0);
        for (int cell = 0; cell < 15; ++cell) assert(result[cell] >= 0 && result[cell] <= SCATTER);
        assert((result.size() - 16) % 2 == 0);
        for (std::size_t i = 16; i < result.size(); i += 2) {
            assert(result[i] == 0 || result[i] == -1);
            assert(result[i + 1] >= 3 && result[i + 1] <= 15);
        }
    }
    std::cout << "100000 engine invariant checks passed\n";
}
