#!/bin/sh
# Gradle wrapper script for Blizi
APP_HOME="$(cd "$(dirname "$0")" && pwd)"
APP_NAME="Gradle"
APP_BASE_NAME=`basename "$0"`
DEFAULT_JVM_OPTS='"-Xmx64m" "-Xms64m"'
MAX_FD="maximum"
MINIMUM_MEM_OPTS=''
MAX_MEM_OPTS=''
CYGWIN=""
MSYS=""
UNAME=$(uname)
case "$UNAME" in
  CYGWIN*) CYGWIN=true ;;
  MINGW*) MSYS=true ;;
esac
if $CYGWIN || $MSYS ; then
  APP_HOME=$(cygpath --path --mixed "$APP_HOME")
  CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
else
  CLASSPATH="$APP_HOME/gradle/wrapper/gradle-wrapper.jar"
fi
if [ -x "$JAVA_HOME/bin/java" ]; then
  JAVACMD="$JAVA_HOME/bin/java"
else
  JAVACMD="java"
fi
exec "$JAVACMD" $DEFAULT_JVM_OPTS $MINIMUM_MEM_OPTS $MAX_MEM_OPTS -classpath "$CLASSPATH" org.gradle.wrapper.GradleWrapperMain "$@"
