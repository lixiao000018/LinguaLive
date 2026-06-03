cmake_minimum_required(VERSION 3.22.1)
project("lingualive_asr" CXX C)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_C_STANDARD 11)

# whisper.cpp source (git submodule)
set(WHISPER_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/whisper.cpp)

# whisper.cpp build options for Android
set(WHISPER_BUILD_TESTS OFF CACHE BOOL "" FORCE)
set(WHISPER_BUILD_EXAMPLES OFF CACHE BOOL "" FORCE)
set(WHISPER_NO_ACCELERATE ON CACHE BOOL "" FORCE)
set(GGML_METAL OFF CACHE BOOL "" FORCE)
set(GGML_CUDA OFF CACHE BOOL "" FORCE)
set(GGML_VULKAN OFF CACHE BOOL "" FORCE)

# Build whisper.cpp if submodule exists
if(EXISTS ${WHISPER_DIR}/CMakeLists.txt)
    add_subdirectory(${WHISPER_DIR} whisper_build EXCLUDE_FROM_ALL)
endif()

# Our JNI library
add_library(lingualive_asr SHARED
    whisper_jni.cpp
    audio_utils.cpp
)

target_include_directories(lingualive_asr PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

if(EXISTS ${WHISPER_DIR}/include)
    target_include_directories(lingualive_asr PRIVATE
        ${WHISPER_DIR}/include
        ${WHISPER_DIR}/ggml/include
    )
    target_compile_definitions(lingualive_asr PRIVATE HAS_WHISPER)
endif()

if(TARGET whisper)
    target_link_libraries(lingualive_asr whisper)
endif()

find_library(log-lib log)
find_library(android-lib android)
target_link_libraries(lingualive_asr ${log-lib} ${android-lib})

target_compile_options(lingualive_asr PRIVATE
    -O3
    -ffast-math
    -DNDEBUG
)
