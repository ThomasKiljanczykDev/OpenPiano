# The platform-neutral synth engine. Android and iOS link this target and include only
# include/openpiano_engine.h.
add_library(openpiano_engine STATIC
    src/openpiano_engine.cpp
    src/openpiano_engine_selftest.cpp
    src/SynthEngine.cpp
    src/Reverb.cpp
    src/Limiter.cpp
)

target_compile_features(openpiano_engine PUBLIC cxx_std_17)
target_include_directories(openpiano_engine
    PUBLIC ${CMAKE_CURRENT_SOURCE_DIR}/include
    PRIVATE ${CMAKE_CURRENT_SOURCE_DIR} ${CMAKE_CURRENT_SOURCE_DIR}/src
)
set_target_properties(openpiano_engine PROPERTIES POSITION_INDEPENDENT_CODE ON)

# Vendored single-header sources warn heavily; keep the project's own warnings strict.
set_source_files_properties(src/SynthEngine.cpp PROPERTIES COMPILE_FLAGS "-Wno-everything")
target_compile_options(openpiano_engine PRIVATE -Wall -Wextra -ffast-math)
