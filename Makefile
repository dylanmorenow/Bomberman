# Nangor Blast - Makefile
# Semua target memanggil Gradle Wrapper, jadi tidak perlu install Gradle.
# Windows: jalankan lewat Git Bash / WSL, atau pakai perintah gradlew.bat di README.

GRADLEW := ./gradlew
APP     := build/install/nangor-blast/bin/nangor-blast

.PHONY: all build run test clean

all: build

## build: compile dan siapkan program di build/install
build:
	$(GRADLEW) installDist

## run: build lalu jalankan game di terminal
run: build
	$(APP)

## test: jalankan unit test
test:
	$(GRADLEW) test

## clean: hapus hasil build dan log
clean:
	$(GRADLEW) clean
	rm -rf logs
