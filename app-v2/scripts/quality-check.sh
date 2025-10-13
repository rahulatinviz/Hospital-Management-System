#!/bin/bash

set -e

echo "🔍 Running comprehensive quality checks..."

echo "1️⃣ Checkstyle..."
mvn checkstyle:check || echo "⚠️  Checkstyle warnings found"

echo ""
echo "2️⃣ PMD..."
mvn pmd:check pmd:cpd-check || echo "⚠️  PMD warnings found"

echo ""
echo "3️⃣ SpotBugs..."
mvn spotbugs:check || echo "⚠️  SpotBugs warnings found"

echo ""
echo "4️⃣ Unit Tests..."
mvn test

echo ""
echo "5️⃣ Code Coverage..."
mvn jacoco:check || echo "⚠️  Coverage threshold not met"

echo ""
echo "✅ Quality checks completed!"
echo "📊 View reports in target/site/"
