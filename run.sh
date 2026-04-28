#!/bin/bash
echo "Starting SmartSpend..."
java -cp "out:lib/mysql-connector.jar" smartspend.ui.SmartSpendUI
