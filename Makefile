.PHONY: all build run clean

GRADLE = ./gradlew

all: build

build:
	$(GRADLE) build

run:
	$(GRADLE) run

clean:
	$(GRADLE) clean