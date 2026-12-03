# Nangor Blast - IF2010 Tugas Besar, Kelompok K1-Q
# Makefile memakai javac langsung, jadi bisa dipakai tanpa internet.
# Gradle (build.gradle) tersedia untuk build lengkap dengan dependensi.

JAVAC     ?= javac
JAVA      ?= java
JFLAGS    ?= -encoding UTF-8 -Xlint:all,-serial --release 17

SRC_DIR   := src/main/java
TEST_DIR  := src/test/java
STUB_DIR  := stubs
OUT_DIR   := build/make/classes
TEST_OUT  := build/make/test-classes

MAIN_CLASS ?= core.Main
MAP        ?=

# Stub (GameWorld, InputAction, Player, BombType) hanya dipakai selama kelas
# aslinya belum ada di src/. Per file: stubs/x/Y.java diabaikan kalau
# src/main/java/x/Y.java sudah ada.
STUB_ALL     := $(shell find $(STUB_DIR) -name '*.java' 2>/dev/null)
STUB_SOURCES := $(foreach f,$(STUB_ALL),$(if $(wildcard $(SRC_DIR)/$(patsubst $(STUB_DIR)/%,%,$(f))),,$(f)))

SOURCES      := $(shell find $(SRC_DIR) -name '*.java')
TEST_SOURCES := $(shell find $(TEST_DIR) -name '*.java' 2>/dev/null)

# Pemisah classpath: ';' di Windows, ':' di Linux/macOS/WSL.
ifeq ($(OS),Windows_NT)
  CP_SEP := ;
else
  CP_SEP := :
endif

.PHONY: all build test-build run preview test sprites clean gradle-build gradle-run help

all: build

help:
	@echo "make build    - kompilasi seluruh source ke $(OUT_DIR)"
	@echo "make run      - jalankan game ($(MAIN_CLASS))"
	@echo "make preview  - validasi & tampilkan map, simulasi Switch (MAP=path opsional)"
	@echo "make test     - jalankan self-test Map & Infra, Player & Bomb, Enemy & Boss"
	@echo "make sprites  - buat sprite pengganti di assets/ (file yang sudah ada tidak ditimpa)"
	@echo "make clean    - hapus hasil build"

build:
	@mkdir -p $(OUT_DIR)
	$(JAVAC) $(JFLAGS) -d $(OUT_DIR) $(SOURCES) $(STUB_SOURCES)
	@echo "Build selesai -> $(OUT_DIR)"

run: build
	$(JAVA) -cp $(OUT_DIR) $(MAIN_CLASS)

test-build: build
	@mkdir -p $(TEST_OUT)
	$(JAVAC) $(JFLAGS) -cp $(OUT_DIR) -d $(TEST_OUT) $(TEST_SOURCES)

preview: test-build
	$(JAVA) -cp $(OUT_DIR)$(CP_SEP)$(TEST_OUT) model.map.MapPreview $(MAP)

test: test-build
	$(JAVA) -cp $(OUT_DIR)$(CP_SEP)$(TEST_OUT) model.map.MapInfraSelfTest
	$(JAVA) -cp $(OUT_DIR)$(CP_SEP)$(TEST_OUT) model.player.PlayerBombSelfTest
	$(JAVA) -cp $(OUT_DIR)$(CP_SEP)$(TEST_OUT) model.enemy.EnemySelfTest

sprites: test-build
	$(JAVA) -Djava.awt.headless=true -cp $(OUT_DIR)$(CP_SEP)$(TEST_OUT) view.SpriteExport assets

clean:
	rm -rf build

gradle-build:
	./gradlew build

gradle-run:
	./gradlew run
