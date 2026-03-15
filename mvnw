#!/bin/sh
# ----------------------------------------------------------------------------
# Licensed to the Apache Software Foundation (ASF) under one
# or more contributor license agreements.  See the NOTICE file
# distributed with this work for additional information
# regarding copyright ownership.  The ASF licenses this file
# to you under the Apache License, Version 2.0 (the
# "License"); you may not use this file except in compliance
# with the License.  You may obtain a copy of the License at
#
#    http://www.apache.org/licenses/LICENSE-2.0
#
# Unless required by applicable law or agreed to in writing,
# software distributed under the License is distributed on an
# "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
# KIND, either express or implied.  See the License for the
# specific language governing permissions and limitations
# under the License.
# ----------------------------------------------------------------------------

# ----------------------------------------------------------------------------
# Apache Maven Wrapper startup batch script, version 3.2.0
# ----------------------------------------------------------------------------

set -e

# Find the project base dir, i.e. the directory that contains the folder ".mvn".
find_maven_basedir() {
  if [ -z "$1" ]; then
    echo "Path not specified to find_maven_basedir"
    return 1
  fi

  basedir="$1"
  wdir="$1"
  while [ "$wdir" != '/' ]; do
    if [ -d "$wdir"/.mvn ]; then
      basedir=$wdir
      break
    fi
    wdir=$(
      cd "$wdir/.."
      pwd
    )
  done
  printf '%s' "$(cd "$basedir" || exit; pwd)"
}

# concatenates all lines of a file
concat_lines() {
  if [ -f "$1" ]; then
    # Remove \r in case we run on Windows within Git Bash
    tr -s '\n' ' ' <"$1" | tr -d '\r'
  fi
}

log() {
  if [ "$MVNW_VERBOSE" = true ]; then
    printf '%s\n' "$1"
  fi
}

BASE_DIR=$(find_maven_basedir "$(dirname "$0")")
if [ -z "$BASE_DIR" ]; then
  exit 1
fi

MAVEN_PROJECTBASEDIR=${MAVEN_BASEDIR:-"$BASE_DIR"}
log "$MAVEN_PROJECTBASEDIR"

##########################################################################################
# Extension to allow automatically downloading the maven-wrapper.jar from Maven-central
# This allows using the maven wrapper in projects that prohibit checking in binary data.
##########################################################################################
if [ -r "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" ]; then
  log "Found .mvn/wrapper/maven-wrapper.jar"
else
  log "Couldn't find .mvn/wrapper/maven-wrapper.jar, downloading it ..."
  if [ -n "$MVNW_REPOURL" ]; then
    wrapperUrl="$MVNW_REPOURL/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
  else
    wrapperUrl="https://repo.maven.apache.org/maven2/org/apache/maven/wrapper/maven-wrapper/3.2.0/maven-wrapper-3.2.0.jar"
  fi
  while IFS="=" read -r key value; do
    # Remove '\r' (to support Windows/Cygwin)
    key=$(echo "$key" | tr -d '\r')
    value=$(echo "$value" | tr -d '\r')
    case "$key" in wrapperUrl)
      wrapperUrl="$value"
      break
      ;;
    esac
  done <"$BASE_DIR/.mvn/wrapper/maven-wrapper.properties"
  log "Downloading from: $wrapperUrl"

  if $javaCmd -version 2>&1 | grep -q "version \"1\.[0-7]\."; then
    log "Detected Java version older than 11, falling back to wget/curl"
    if command -v wget >/dev/null; then
      log "Found wget ... using wget"
      [ "$MVNW_VERBOSE" = true ] && QUIET="" || QUIET="--quiet"
      if [ -z "$MVNW_USERNAME" ] || [ -z "$MVNW_PASSWORD" ]; then
        wget $QUIET "$wrapperUrl" -O "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      else
        wget $QUIET --http-user="$MVNW_USERNAME" --http-password="$MVNW_PASSWORD" "$wrapperUrl" -O "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      fi
    elif command -v curl >/dev/null; then
      log "Found curl ... using curl"
      [ "$MVNW_VERBOSE" = true ] && QUIET="" || QUIET="--silent"
      if [ -z "$MVNW_USERNAME" ] || [ -z "$MVNW_PASSWORD" ]; then
        curl $QUIET -o "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" "$wrapperUrl" -f || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      else
        curl $QUIET --user "$MVNW_USERNAME:$MVNW_PASSWORD" -o "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" "$wrapperUrl" -f || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      fi
    else
      log "Falling back to using Java to download"
      javaSource="$BASE_DIR/.mvn/wrapper/MavenWrapperDownloader.java"
      javaClass="$BASE_DIR/.mvn/wrapper/MavenWrapperDownloader"
      # For security, remove the temporary javaClass if it already exists
      [ -e "$javaClass.class" ] && rm "$javaClass.class"
      if [ -e "$javaSource" ]; then
        if ! command -v javac >/dev/null; then
          die "Cannot find javac executable in PATH"
        fi
        javac "$javaSource" -d "$BASE_DIR/.mvn/wrapper" 2>/dev/null
        javaCmd="$JAVA_HOME/bin/java"
        [ -x "$JAVA_HOME/bin/java" ] || die "ERROR: JAVA_HOME is not set correctly."
        "$javaCmd" -classpath "./.mvn/wrapper" MavenWrapperDownloader "$wrapperUrl" "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      fi
    fi
  else
    log "Downloading using Java"
    "$JAVA_HOME/bin/java" -classpath "./.mvn/wrapper" MavenWrapperDownloader "$wrapperUrl" "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" 2>/dev/null || (
      log "Falling back to curl/wget"
      if command -v curl >/dev/null; then
        curl -o "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" "$wrapperUrl" -f --silent || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      elif command -v wget >/dev/null; then
        wget --quiet "$wrapperUrl" -O "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar" || rm -f "$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
      fi
    )
  fi
fi
##########################################################################################
# End of extension
##########################################################################################

# If specified, validate the SHA-256 sum of the Maven wrapper jar file
WRAPPER_SHA_256_SUM=""
# shellcheck disable=SC2086
for arg in $MAVEN_OPTS; do
  case $arg in
  -Dmaven.wrapper.sha256sum=*)
    WRAPPER_SHA_256_SUM="${arg#-Dmaven.wrapper.sha256sum=}"
    break
    ;;
  esac
done
if [ -n "$WRAPPER_SHA_256_SUM" ]; then
  validateMavenWrapper() {
    localMatchTarget="$1  $BASE_DIR/.mvn/wrapper/maven-wrapper.jar"
    if command -v sha256sum >/dev/null; then
      echo "$localMatchTarget" | sha256sum --check >/dev/null 2>&1 ||
        die "Error: Failed to validate Maven wrapper SHA-256, your Maven wrapper installation is corrupt. The validation was done using the sha256sum command."
    elif command -v shasum >/dev/null; then
      echo "$localMatchTarget" | shasum --check >/dev/null 2>&1 ||
        die "Error: Failed to validate Maven wrapper SHA-256, your Maven wrapper installation is corrupt. The validation was done using the shasum command."
    else
      echo "Warning: Failed to validate Maven wrapper SHA-256 - no suitable checksum utility found"
    fi
  }
  validateMavenWrapper "$WRAPPER_SHA_256_SUM"
fi

MAVEN_OPTS="$(concat_lines "$MAVEN_PROJECTBASEDIR/.mvn/jvm.config") $MAVEN_OPTS"

# shellcheck disable=SC2086
javaCmd="$JAVA_HOME/bin/java"
[ -x "$JAVA_HOME/bin/java" ] || die "ERROR: JAVA_HOME is not set correctly."

WRAPPER_LAUNCHER="org.apache.maven.wrapper.MavenWrapperMain"
WRAPPER_CLASSPATH="$BASE_DIR/.mvn/wrapper/maven-wrapper.jar"

# shellcheck disable=SC2086
exec "$javaCmd" \
  $MAVEN_OPTS \
  $MAVEN_DEBUG_OPTS \
  -classpath "$WRAPPER_CLASSPATH" \
  "-Dmaven.multiModuleProjectDirectory=$MAVEN_PROJECTBASEDIR" \
  "$WRAPPER_LAUNCHER" "$@"
