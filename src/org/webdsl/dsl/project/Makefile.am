bin_SCRIPTS = webdsl webdsl-plugins webdsl.bat webdsl-eclipseplugin webdsl-eclipseplugin.bat

WEBDSL_TEMPLATES= \
  $(wildcard new_project/*.app) \
  $(wildcard new_project/stylesheets/*.css) \
  $(wildcard new_project/search/*.app) \
  $(wildcard new_project/search/analyzerfiles/*.txt) \
  $(wildcard new_project/images/*.*) \
  template-java-servlet/webdsl-reindex \
  $(wildcard template-java-servlet/build.*) \
  $(wildcard template-java-servlet/licenses/*) \
  $(wildcard template-java-servlet/src-template/*.properties) \
  $(wildcard template-java-servlet/src-template/*.xml) \
  $(wildcard template-java-servlet/src-template/utils/*.java) \
  $(wildcard template-java-servlet/html/*) \
  $(wildcard template-java-servlet/tomcat/*) \
  $(wildcard template-java-servlet/tomcat/.keystore) \
  $(wildcard template-java-servlet/javascript/*) \
  $(wildcard template-java-servlet/images/*.gif) \
  $(wildcard template-java-servlet/images/*.png) \
  $(wildcard template-java-servlet/stylesheets/*) \
  $(wildcard template-webdsl/*)

EXTRA_DIST = \
  webdsl.bat \
  webdsl-eclipseplugin.bat \
  sync-libraries.xml \
  template-java-servlet/lib/pom.xml \
  template-java-servlet/lib-test/pom.xml \
  $(wildcard template-java-servlet/bundled/*.jar) \
  $(wildcard template-java-servlet/bundled-test/*.jar) \
  test-library-sync.sh \
  $(WEBDSL_TEMPLATES) \
  testnewproject.sh
  
TESTS = testnewproject.sh test-library-sync.sh

COMPILE_JARS = template-java-servlet/generated/lib/webdsl-support.jar template-java-servlet/generated/lib/webdsl-built-ins.jar

# JARs are installed by install-data-hook after Maven has refreshed them.
nobase_dist_pkgdata_DATA = \
  $(WEBDSL_TEMPLATES) \
  webdsl-build.xml \
  webdsl-build-command.xml \
  webdsl-build-deploy.xml \
  webdsl-build-new.xml \
  webdsl-build-help.xml \
  webdsl-build-check.xml \
  webdsl-build-clean.xml \
  webdsl-build-eclipse.xml \
  webdsl-build-eclipse-plugin-entry.xml \
  webdsl-build-index.xml

# probably enough depth
JAVA_RUNTIME_DEPS = \
  $(wildcard $(top_srcdir)/java-runtime/src/*.java) \
  $(wildcard $(top_srcdir)/java-runtime/src/*/*.java) \
  $(wildcard $(top_srcdir)/java-runtime/src/*/*/*.java) \
  $(wildcard $(top_srcdir)/java-runtime/src/*/*/*/*.java) \
  $(wildcard $(top_srcdir)/java-runtime/src/*/*/*/*/*.java) \
  $(wildcard $(top_srcdir)/java-runtime/src/*/*/*/*/*/*.java) \
  $(wildcard $(top_srcdir)/java-runtime/src/*/*/*/*/*/*/*.java)
  
all-local: template-java-servlet/generated/lib/webdsl-support.jar

template-java-servlet/generated/lib/webdsl-support.jar : $(JAVA_RUNTIME_DEPS) template-java-servlet/lib/pom.xml template-java-servlet/lib-test/pom.xml sync-libraries.xml $(wildcard template-java-servlet/bundled/*.jar) $(wildcard template-java-servlet/bundled-test/*.jar)
# update jar files
	cd $(top_srcdir)/src/org/webdsl/dsl/project/template-java-servlet/lib/ && \
	mvn clean dependency:copy-dependencies -DoutputDirectory=target/dependency
	cd $(top_srcdir)/src/org/webdsl/dsl/project/template-java-servlet/lib-test/ && \
	mvn clean dependency:copy-dependencies -DoutputDirectory=target/dependency
	ant -f $(srcdir)/sync-libraries.xml assemble
# compile java runtime classes
	ant -f $(top_srcdir)/java-runtime/build.xml deploy
	ant -f $(srcdir)/sync-libraries.xml clean-legacy

# precompile built-in.app, see precompile-built-ins
install-data-hook: template-java-servlet/generated/lib/webdsl-support.jar
	ant -f $(srcdir)/sync-libraries.xml -Ddestination="$(DESTDIR)$(pkgdatadir)/template-java-servlet" install
	echo 'precompiling built-in.app'
	(cd $(top_srcdir)/precompile-built-ins/ && "$(bindir)/webdsl" cleanall check > compile_output.txt 2>&1) || { cat $(top_srcdir)/precompile-built-ins/compile_output.txt; exit 1; }
	cat $(top_srcdir)/precompile-built-ins/compile_output.txt
	echo 'finished precompiling built-in.app'
	ant -f $(top_srcdir)/precompile-built-ins/build.xml deploy
	cp template-java-servlet/generated/lib/webdsl-built-ins.jar $(pkgdatadir)/template-java-servlet/lib
#
# extra files needed to be able to build the Eclipse plugin directly from compiler build output (e.g. using http://hydra.nixos.org/job/webdsl/trunk/buildJavaZip)
#
	cp webdsl webdsl-plugins webdsl.bat webdsl-eclipseplugin webdsl-eclipseplugin.bat $(pkgdatadir)/
	mkdir -p $(pkgdatadir)/plugin-build-deps
#	cp -R $(JAVA_FRONT)/share/java-front/ $(pkgdatadir)/plugin-build-deps/java-front/
#	chmod -R +w $(pkgdatadir)/plugin-build-deps/java-front/ #copied from nix store, marked as read-only, breaks subsequent make install

install-data-local:
	mkdir -p $(pkgdatadir)/new_project
	mkdir -p $(pkgdatadir)/template-java-servlet
	mkdir -p $(pkgdatadir)/template-java-servlet/lib
	mkdir -p $(pkgdatadir)/template-java-servlet/src-template
	mkdir -p $(pkgdatadir)/template-java-servlet/src-template/utils
	mkdir -p $(pkgdatadir)/template-webdsl

bootclean:
