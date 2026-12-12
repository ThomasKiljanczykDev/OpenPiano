#!/usr/bin/env bash
# Fails when an APK holds Firebase, Crashlytics, or Google Play services code or files.
# The foss flavor must ship none of them.
set -euo pipefail

if [ "$#" -eq 0 ]; then
  echo "usage: $0 <apk>..." >&2
  exit 2
fi

status=0
for apk in "$@"; do
  classes=$(unzip -p "${apk}" 'classes*.dex' | grep -ac -e 'Lcom/google/firebase/' -e 'Lcom/google/android/gms/' || true)
  entries=$(unzip -l "${apk}" | grep -ic -e firebase -e crashlytics -e 'com/google/android/gms' || true)
  if [ "${classes}" -ne 0 ] || [ "${entries}" -ne 0 ]; then
    echo "::error::${apk} holds Firebase or Play services code: ${classes} dex matches, ${entries} file entries."
    status=1
  else
    echo "${apk}: no Firebase or Play services code."
  fi
done
exit "${status}"
