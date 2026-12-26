cmake_minimum_required(VERSION 3.22.1)
project(miniten_bridge LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

add_library(
    miniten_bridge
    SHARED
    miniten_jni.cpp
)

find_library(log-lib log)
find_library(android-lib android)
find_library(egl-lib EGL)
find_library(gles3-lib GLESv3)

target_link_libraries(
    miniten_bridge
    ${log-lib}
    ${android-lib}
    ${egl-lib}
    ${gles3-lib}
    dl
)

target_compile_options(
    miniten_bridge
    PRIVATE
    -Wall
    -Wextra
    -O2
)
