cmake_minimum_required(VERSION 3.22.1)
project(openpiano_audio LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

find_package(oboe REQUIRED CONFIG)

add_subdirectory(${CMAKE_CURRENT_SOURCE_DIR}/../../../../audio/engine ${CMAKE_CURRENT_BINARY_DIR}/engine)

add_library(openpiano_audio SHARED
    OboeAudioEngine.cpp
    jni_bridge.cpp
)

target_include_directories(openpiano_audio PRIVATE ${CMAKE_CURRENT_SOURCE_DIR})
target_link_libraries(openpiano_audio PRIVATE openpiano_engine oboe::oboe android log)
target_compile_options(openpiano_audio PRIVATE -Wall -Wextra -ffast-math)
