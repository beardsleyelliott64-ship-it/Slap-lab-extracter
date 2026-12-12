cmake_minimum_required(VERSION 3.22.1)
project(phantomloader CXX)
add_library(phantomloader SHARED loader.cpp)
target_link_libraries(phantomloader dl log)
