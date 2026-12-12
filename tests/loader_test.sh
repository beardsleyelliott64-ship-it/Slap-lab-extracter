#!/bin/sh
# Host test of loader_core.h (needs g++). Does not test Android or ARM64.
set -e
cd "$(dirname "$0")"; T=$(mktemp -d)
printf '#include <cstdio>\nextern "C"{void setup(void*){puts("setup");}void load(){puts("load");}}\n' > $T/p.cpp
printf '#include <cstdio>\n#include "loader_core.h"\nint main(int,char**v){puts(loadPlugin(v[1]).c_str());}\n' > $T/m.cpp
g++ -shared -fPIC $T/p.cpp -o $T/p.so
g++ -I../app/src/main/cpp $T/m.cpp -o $T/m -ldl
$T/m $T/p.so; $T/m $T/missing.so
rm -rf $T
