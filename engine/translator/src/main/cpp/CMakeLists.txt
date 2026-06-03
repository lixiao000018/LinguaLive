cmake_minimum_required(VERSION 3.22.1)
project("lingualive_translator" CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# CTranslate2 source (git submodule at third_party/CTranslate2)
set(CT2_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/CTranslate2)
set(SP_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/sentencepiece)

# Build options for CTranslate2 on Android
set(WITH_MKL OFF CACHE BOOL "" FORCE)
set(WITH_CUDA OFF CACHE BOOL "" FORCE)
set(WITH_CUDNN OFF CACHE BOOL "" FORCE)
set(WITH_DNNL OFF CACHE BOOL "" FORCE)
set(WITH_OPENBLAS OFF CACHE BOOL "" FORCE)
set(WITH_RUY ON CACHE BOOL "" FORCE)
set(OPENMP_RUNTIME NONE CACHE STRING "" FORCE)
set(BUILD_CLI OFF CACHE BOOL "" FORCE)
set(BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(RUY_MINIMAL_BUILD ON CACHE BOOL "" FORCE)
set(RUY_ENABLE_INSTALL OFF CACHE BOOL "" FORCE)

# SentencePiece build options
set(SPM_ENABLE_SHARED OFF CACHE BOOL "" FORCE)
set(SPM_ENABLE_TCMALLOC OFF CACHE BOOL "" FORCE)

# Add CTranslate2 if submodule exists
if(EXISTS ${CT2_DIR}/CMakeLists.txt)
    add_subdirectory(${CT2_DIR} ctranslate2_build EXCLUDE_FROM_ALL)
endif()

# Add SentencePiece if submodule exists
if(EXISTS ${SP_DIR}/CMakeLists.txt)
    add_subdirectory(${SP_DIR} sentencepiece_build EXCLUDE_FROM_ALL)
endif()

# Our wrapper library
add_library(lingualive_translator SHARED
    translator_jni.cpp
    nllb_wrapper.cpp
)

target_include_directories(lingualive_translator PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

# Link CTranslate2 and SentencePiece
if(TARGET ctranslate2)
    target_include_directories(lingualive_translator PRIVATE
        ${CT2_DIR}/include
    )
    target_link_libraries(lingualive_translator ctranslate2)
endif()

if(TARGET sentencepiece-static)
    target_include_directories(lingualive_translator PRIVATE
        ${SP_DIR}/src
    )
    target_link_libraries(lingualive_translator sentencepiece-static)
endif()

if(TARGET ctranslate2 AND TARGET sentencepiece-static)
    target_compile_definitions(lingualive_translator PRIVATE HAS_CTRANSLATE2)
endif()

find_library(log-lib log)
find_library(android-lib android)
target_link_libraries(lingualive_translator ${log-lib} ${android-lib})

# Optimization flags
target_compile_options(lingualive_translator PRIVATE
    -O3
    -ffast-math
    -DNDEBUG
)
