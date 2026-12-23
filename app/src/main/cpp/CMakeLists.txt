cmake_minimum_required(VERSION 3.22.1)

project(singto_native LANGUAGES CXX)

add_library(
    singto_native
    SHARED
    singto_native.cpp
)

target_compile_features(singto_native PRIVATE cxx_std_17)
target_compile_options(
    singto_native
    PRIVATE
    -Wall
    -Wextra
    -Werror
    -O2
    -fvisibility=hidden
    -fstack-protector-strong
    -fno-exceptions
    -fno-rtti
    -D_FORTIFY_SOURCE=2
)
target_link_options(
    singto_native
    PRIVATE
    -Wl,-z,relro
    -Wl,-z,now
)
