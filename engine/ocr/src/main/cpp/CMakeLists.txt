cmake_minimum_required(VERSION 3.22.1)
project("lingualive_ocr" CXX C)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

# Paddle-Lite prebuilt library
set(PADDLE_LITE_DIR ${CMAKE_CURRENT_SOURCE_DIR}/third_party/Paddle-Lite)

# Our JNI library
add_library(lingualive_ocr SHARED
    paddle_ocr_jni.cpp
    ocr_wrapper.cpp
)

target_include_directories(lingualive_ocr PRIVATE
    ${CMAKE_CURRENT_SOURCE_DIR}
)

# Paddle-Lite headers and prebuilt lib
if(EXISTS ${PADDLE_LITE_DIR}/include)
    target_include_directories(lingualive_ocr PRIVATE
        ${PADDLE_LITE_DIR}/include
    )
    target_compile_definitions(lingualive_ocr PRIVATE HAS_PADDLE_LITE)

    # Link prebuilt Paddle-Lite
    add_library(paddle_light_api SHARED IMPORTED)
    set_target_properties(paddle_light_api PROPERTIES
        IMPORTED_LOCATION ${PADDLE_LITE_DIR}/lib/${ANDROID_ABI}/libpaddle_light_api_shared.so
    )
    target_link_libraries(lingualive_ocr paddle_light_api)
endif()

find_library(log-lib log)
find_library(android-lib android)
find_library(jnigraphics-lib jnigraphics)
target_link_libraries(lingualive_ocr ${log-lib} ${android-lib} ${jnigraphics-lib})

target_compile_options(lingualive_ocr PRIVATE
    -O3
    -ffast-math
    -DNDEBUG
)
