#!/bin/bash
# Maven wrapper script that ensures Java 17 is used
# Usage: ./mvnw-java17.sh clean install
#        ./mvnw-java17.sh test
#        ./mvnw-java17.sh clean package

export JAVA_HOME=/Users/rahulchauhan/Library/Java/JavaVirtualMachines/corretto-17.0.15/Contents/Home
mvn "$@"
