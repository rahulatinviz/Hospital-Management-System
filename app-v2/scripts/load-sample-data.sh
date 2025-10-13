#!/bin/bash

# ========================================
# Load Sample Data Script
# ========================================
# This script loads sample data into the Hospital Management System database
#
# Usage:
#   ./scripts/load-sample-data.sh
#
# Prerequisites:
#   - MySQL server must be running
#   - Application must have run at least once (so Hibernate creates the schema)
#   - Database credentials should match application.properties
# ========================================

set -e

echo "=========================================="
echo "Hospital Management System"
echo "Sample Data Loader"
echo "=========================================="
echo ""

# Database configuration (update these if different)
DB_HOST="${DB_HOST:-localhost}"
DB_PORT="${DB_PORT:-3306}"
DB_NAME="${DB_NAME:-hospital_v2_db}"
DB_USER="${DB_USER:-root}"
DB_PASSWORD="${DB_PASSWORD:-12345678}"
SQL_FILE="database/init/02-sample-data-fixed.sql"

# Check if SQL file exists
if [ ! -f "$SQL_FILE" ]; then
    echo "❌ Error: Sample data file not found: $SQL_FILE"
    exit 1
fi

echo "📋 Configuration:"
echo "   Database Host: $DB_HOST"
echo "   Database Port: $DB_PORT"
echo "   Database Name: $DB_NAME"
echo "   Database User: $DB_USER"
echo "   SQL File: $SQL_FILE"
echo ""

# Check if mysql command is available
if ! command -v mysql &> /dev/null; then
    echo "❌ Error: mysql command not found. Please install MySQL client."
    exit 1
fi

# Test database connection
echo "🔍 Testing database connection..."
if ! mysql -h"$DB_HOST" -P"$DB_PORT" -u"$DB_USER" -p"$DB_PASSWORD" -e "SELECT 1;" "$DB_NAME" &> /dev/null; then
    echo "❌ Error: Cannot connect to database. Please check:"
    echo "   - MySQL server is running"
    echo "   - Database credentials are correct"
    echo "   - Database '$DB_NAME' exists"
    exit 1
fi
echo "✅ Database connection successful"
echo ""

# Check if tables exist
echo "🔍 Checking if database schema exists..."
TABLE_COUNT=$(mysql -h"$DB_HOST" -P"$DB_PORT" -u"$DB_USER" -p"$DB_PASSWORD" -N -e "SELECT COUNT(*) FROM information_schema.tables WHERE table_schema = '$DB_NAME';" 2>/dev/null || echo "0")

if [ "$TABLE_COUNT" -eq "0" ]; then
    echo "⚠️  Warning: No tables found in database '$DB_NAME'"
    echo "   Please run the Spring Boot application first to create the schema."
    echo "   Tables will be auto-created by Hibernate on first startup."
    exit 1
fi
echo "✅ Found $TABLE_COUNT tables in database"
echo ""

# Ask for confirmation
read -p "⚠️  This will INSERT sample data into the database. Continue? (y/N): " -n 1 -r
echo ""
if [[ ! $REPLY =~ ^[Yy]$ ]]; then
    echo "❌ Operation cancelled"
    exit 1
fi

# Load sample data
echo ""
echo "📥 Loading sample data..."
if mysql -h"$DB_HOST" -P"$DB_PORT" -u"$DB_USER" -p"$DB_PASSWORD" "$DB_NAME" < "$SQL_FILE"; then
    echo ""
    echo "=========================================="
    echo "✅ Sample data loaded successfully!"
    echo "=========================================="
    echo ""
    echo "📊 Sample Data Summary:"
    echo "   • 8 Categories (Employee Roles)"
    echo "   • 8 Blood Groups"
    echo "   • 3 Shift Times"
    echo "   • 5 Room Types"
    echo "   • 10 Rooms"
    echo "   • 10 Employees (various roles)"
    echo "   • 5 Patients"
    echo "   • 5 Diseases"
    echo "   • 10 Drugs (pharmacy inventory)"
    echo "   • 7 Drug Sales"
    echo "   • 3 Bed Bookings"
    echo "   • 4 Messages"
    echo ""
    echo "🔐 Login Credentials (password: password123):"
    echo "   Admin:        admin / admin@hospital.com"
    echo "   Doctor:       dr.sarah / sarah.johnson@hospital.com"
    echo "   Nurse:        nurse.emily / emily.brown@hospital.com"
    echo "   Pharmacist:   pharm.robert / robert.davis@hospital.com"
    echo "   Receptionist: recep.lisa / lisa.wilson@hospital.com"
    echo "   Accountant:   acc.daniel / daniel.martinez@hospital.com"
    echo ""
    echo "🌐 Access the application at: http://localhost:8080"
    echo "=========================================="
else
    echo ""
    echo "❌ Error loading sample data"
    echo "Please check the SQL file for errors"
    exit 1
fi
