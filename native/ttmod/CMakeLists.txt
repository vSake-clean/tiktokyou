# Replacement libttmod.so: current LSPlant + wrapper around the original library.
# Built by tools/build_native.py (NDK toolchain, Ninja, -DLSPLANT_DIR=<LSPlant checkout>).
cmake_minimum_required(VERSION 3.28)
project(ttmod C CXX)

set(CMAKE_CXX_STANDARD 23)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

if (NOT LSPLANT_DIR)
    message(FATAL_ERROR "Pass -DLSPLANT_DIR=<path to a JingMatrix/LSPlant checkout>")
endif ()

# LSPlant as a static library (its CMake also builds DexBuilder).
set(LSPLANT_BUILD_SHARED OFF CACHE BOOL "" FORCE)
add_subdirectory(${LSPLANT_DIR}/lsplant/src/main/jni lsplant EXCLUDE_FROM_ALL)

# xDL with the prefix lookup LSPlant's test module adds (resolves libart symbols from .gnu_debugdata).
set(XDL_DIR ${LSPLANT_DIR}/test/src/main/jni)
set(XDL_SRC ${XDL_DIR}/external/xDL/xdl/src/main/cpp)

add_library(ttmod SHARED
        ttmod.cpp
        ${XDL_DIR}/xdl.c
        ${XDL_SRC}/xdl_iterate.c
        ${XDL_SRC}/xdl_linker.c
        ${XDL_SRC}/xdl_lzma.c
        ${XDL_SRC}/xdl_util.c)
target_include_directories(ttmod PRIVATE ${XDL_DIR} ${LSPLANT_DIR}/lsplant/src/main/jni/include)
# shadowhook_hook_func_addr_2 flag used by the original library for its ART hooks (UNIQUE mode).
target_compile_definitions(ttmod PRIVATE TTMOD_SHADOWHOOK_UNIQUE_FLAG=2)
set_target_properties(ttmod PROPERTIES CXX_SCAN_FOR_MODULES ON)
target_compile_options(ttmod PRIVATE -fvisibility=hidden -ffunction-sections -fdata-sections)
target_link_options(ttmod PRIVATE
        -Wl,--gc-sections
        -Wl,--exclude-libs,ALL
        -Wl,-z,max-page-size=16384)
target_link_libraries(ttmod PRIVATE lsplant_static log dl)

add_custom_command(TARGET ttmod POST_BUILD
        COMMAND ${CMAKE_STRIP} --strip-unneeded $<TARGET_FILE:ttmod>)
