cmake_minimum_required(VERSION 3.22.1)
project("lingualive_tts" CXX C)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Third-party paths
set(PIPER_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/piper-phonemize)
set(ORT_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/onnxruntime)

# ONNX Runtime (prebuilt for Android arm64)
if(EXISTS ${ORT_DIR}/include)
    set(ORT_INCLUDE_DIR ${ORT_DIR}/include)
    set(ORT_LIB_DIR ${ORT_DIR}/lib/${ANDROID_ABI})
endif()

# espeak-ng options
set(USE_ASYNC OFF CACHE BOOL "" FORCE)
set(BUILD_SHARED_LIBS OFF CACHE BOOL "" FORCE)

# Add piper-phonemize if available
if(EXISTS ${PIPER_DIR}/CMakeLists.txt)
    add_subdirectory(${PIPER_DIR} piper_phonemize_build EXCLUDE_FROM_ALL)
endif()

# Our JNI library
add_library(lingualive_tts SHARED
    piper_jni.cpp
    piper_wrapper.cpp
)

target_include_directories(lingualive_tts PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

# ONNX Runtime headers and lib
if(EXISTS "${ORT_INCLUDE_DIR}")
    target_include_directories(lingualive_tts PRIVATE ${ORT_INCLUDE_DIR})
    target_compile_definitions(lingualive_tts PRIVATE HAS_ONNXRUNTIME)

    # Link prebuilt ONNX Runtime
    add_library(onnxruntime SHARED IMPORTED)
    set_target_properties(onnxruntime PROPERTIES
        IMPORTED_LOCATION ${ORT_LIB_DIR}/libonnxruntime.so
    )
    target_link_libraries(lingualive_tts onnxruntime)
endif()

# piper-phonemize
if(TARGET piper_phonemize)
    target_link_libraries(lingualive_tts piper_phonemize)
    target_compile_definitions(lingualive_tts PRIVATE HAS_PIPER_PHONEMIZE)
endif()

find_library(log-lib log)
find_library(android-lib android)
target_link_libraries(lingualive_tts ${log-lib} ${android-lib})

target_compile_options(lingualive_tts PRIVATE
    -O3
    -ffast-math
    -DNDEBUG
)
