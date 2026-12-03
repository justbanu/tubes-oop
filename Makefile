JAVA ?= java
JAVAC ?= javac
SOURCES := $(shell find src/main/java -name '*.java')
TESTS := $(shell find src/test/java -name '*.java')
ASSETS := $(wildcard assets/*.png assets/font/*.ttf assets/font/*.otf assets/font/*.txt)

.PHONY: all build run gui web test gui-smoke integration smoke docs clean
all: build
build: build/nangor-blast.jar

web: build
	cp build/nangor-blast.jar web/nangor-blast.jar

build/nangor-blast.jar: $(SOURCES) $(ASSETS) assets assets/font config/green-garden.map config/green-garden.properties
	mkdir -p build/classes
	$(JAVAC) --release 17 -Xlint:all -Werror -d build/classes $(SOURCES)
	jar --create --file $@ --main-class nangor.Main -C build/classes . -C . config $(foreach asset,$(ASSETS),-C . $(asset))

run: build
	$(JAVA) -jar build/nangor-blast.jar

gui: build
	$(JAVA) -jar build/nangor-blast.jar --gui

build/test-classes/.stamp: build/nangor-blast.jar $(TESTS)
	mkdir -p build/test-classes
	$(JAVAC) --release 17 -Xlint:all -Werror -cp build/classes -d build/test-classes $(TESTS)
	touch $@

test: build/test-classes/.stamp
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.RulesTest
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.IntegrationTest
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.TerminalRendererTest
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.CampaignTest
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.BonusTest
	$(JAVA) -ea -Djava.awt.headless=true -cp build/nangor-blast.jar:build/test-classes nangor.gui.GuiRenderTest
	$(JAVA) -ea -Djava.awt.headless=true -cp build/nangor-blast.jar:build/test-classes nangor.gui.IntroScreenTest
	$(JAVA) -ea -Djava.awt.headless=true -cp build/nangor-blast.jar:build/test-classes nangor.gui.MenuTransitionTest

integration: build/test-classes/.stamp
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.IntegrationTest
	$(JAVA) -ea -cp build/nangor-blast.jar:build/test-classes nangor.core.CampaignTest

gui-smoke: test
	$(JAVA) -ea -Djava.awt.headless=false -cp build/nangor-blast.jar:build/test-classes nangor.gui.GuiSmokeTest

smoke: build
	python3 scripts/terminal_smoke.py

docs:
	python3 scripts/build_docs.py

clean:
	rm -rf build target web/nangor-blast.jar
