cmake_minimum_required(VERSION 3.22.1)

project("krishna_licence_secrets")

# Add the native library
add_library(
    krishna_secrets
    SHARED
    native_secrets.cpp
    jni_interface.cpp
)

# Find and link required libraries
find_library(
    log-lib
    log
)

target_link_libraries(
    krishna_secrets
    ${log-lib}
)

# Compiler flags for security
target_compile_options(krishna_secrets PRIVATE
    -O2
    -fvisibility=hidden
    -fvisibility-inlines-hidden
    -fstack-protector-strong
    -D_FORTIFY_SOURCE=2
    -fPIC
)

# Linker flags for security
target_link_options(krishna_secrets PRIVATE
    -Wl,-z,relro
    -Wl,-z,now
    -Wl,--strip-all
)
