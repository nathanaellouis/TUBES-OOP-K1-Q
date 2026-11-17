# =============================================================
# Makefile - Nangor Blast
# IF2010 Pemrograman Berorientasi Objek - K-01 Kelompok Q
#
# Makefile ini membungkus Gradle Wrapper (gradlew) sehingga
# program bisa di-build dan dijalankan dengan satu perintah.
# =============================================================

# Pilih Gradle Wrapper sesuai sistem operasi
ifeq ($(OS),Windows_NT)
	GRADLEW := gradlew.bat
else
	GRADLEW := ./gradlew
endif

.DEFAULT_GOAL := help
.PHONY: help build run test clean rebuild

help: 
	@echo "Perintah yang tersedia:"
	@echo "  make build    - Kompilasi program dan membuat file .jar"
	@echo "  make run      - Menjalankan program"
	@echo "  make test     - Menjalankan seluruh test"
	@echo "  make clean    - Menghapus hasil build"
	@echo "  make rebuild  - clean lalu build ulang"

build: ## Kompilasi + membuat .jar (tanpa menjalankan test)
	$(GRADLEW) build -x test

run: ## Menjalankan program (otomatis compile jika ada perubahan)
	$(GRADLEW) run

test: ## Menjalankan unit test dan integration test
	$(GRADLEW) test

clean: ## Menghapus folder build
	$(GRADLEW) clean

rebuild: clean build ## Build ulang dari awal
