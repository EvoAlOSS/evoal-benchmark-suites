// Computes the values of the 15 CEC 2013 LSGO functions with the official C++ code at fixed points
//   and prints them as CSV (function,point,value). The plugin's tests compare its values with them.
//
// The points:
//   zero      x_i = 0
//   optimum   x = xopt (f12: xopt + 1, the minimum of Rosenbrock's function), but not for f14,
//             whose overlapping variables have a different shift in each subcomponent
//   grid-<k>  x_i = lb + (ub - lb) * ((7919 * i + 104729 * k) mod 1000) / 999, k = 1, 2, 3, with
//             integer arithmetic and one rounding per operation, so the tests compute the same doubles
//
// Built and run by create-reference-values.sh.

#include "Header.h"

#include <cstdio>
#include <fstream>
#include <string>
#include <vector>

// the function object of an id, as in the official demo.cpp
Benchmarks* generateFuncObj(int funcID) {
  switch (funcID) {
    case 1: return new F1();
    case 2: return new F2();
    case 3: return new F3();
    case 4: return new F4();
    case 5: return new F5();
    case 6: return new F6();
    case 7: return new F7();
    case 8: return new F8();
    case 9: return new F9();
    case 10: return new F10();
    case 11: return new F11();
    case 12: return new F12();
    case 13: return new F13();
    case 14: return new F14();
    case 15: return new F15();
  }
  cerr << "unknown function " << funcID << endl;
  exit(EXIT_FAILURE);
}

static std::vector<double> readValues(const std::string& name) {
  std::ifstream file(name);
  if (!file.is_open()) {
    cerr << "cannot open " << name << endl;
    exit(EXIT_FAILURE);
  }
  std::vector<double> values;
  std::string value;
  while (std::getline(file, value)) {
    if (!value.empty()) {
      values.push_back(std::stod(value));
    }
  }
  return values;
}

static void print(int function, const char* point, Benchmarks* benchmark, std::vector<double> x) {
  // compute may change its argument, so it gets a copy
  printf("%d,%s,%.17g\n", function, point, benchmark->compute(x.data()));
}

int main() {
  printf("function,point,value\n");

  for (int function = 1; function <= 15; ++function) {
    const int dimension = (function == 13 || function == 14) ? 905 : 1000;
    const double lb = readValues("bounds/F" + std::to_string(function) + "-lb.txt")[0];
    const double ub = readValues("bounds/F" + std::to_string(function) + "-ub.txt")[0];
    Benchmarks* benchmark = generateFuncObj(function);

    print(function, "zero", benchmark, std::vector<double>(dimension, 0.0));

    if (function != 14) {
      std::vector<double> optimum = readValues("cdatafiles/F" + std::to_string(function) + "-xopt.txt");
      optimum.resize(dimension);
      if (function == 12) {
        for (double& value : optimum) {
          value += 1.0;
        }
      }
      print(function, "optimum", benchmark, optimum);
    }

    for (int k = 1; k <= 3; ++k) {
      std::vector<double> x(dimension);
      for (int i = 0; i < dimension; ++i) {
        x[i] = lb + (ub - lb) * ((7919L * i + 104729L * k) % 1000) / 999.0;
      }
      const std::string point = "grid-" + std::to_string(k);
      print(function, point.c_str(), benchmark, x);
    }

    delete benchmark;
  }
  return 0;
}
