#!/bin/bash
# Eight Exam Frontend dev server 开机自启 & 崩溃重启
export PATH=/home/bing/.local/bin:$PATH
export NODE_OPTIONS=--openssl-legacy-provider
APP=/home/bing/Documents/trae_projects/MedTrainExam/eight-exam-open/eight-ui
LOG=/home/bing/Documents/trae_projects/MedTrainExam/eight-exam-open/logs/frontend-systemd.log
mkdir -p "$(dirname "$LOG")"
if ss -ltn 2>/dev/null | grep -q ':1024 '; then
  echo "$(date '+%F %T') frontend already running on 1024, skip" >> "$LOG"
  exit 0
fi
cd "$APP" || exit 1
export port=1024
while true; do
  ./node_modules/.bin/vue-cli-service serve >> "$LOG" 2>&1
  echo "$(date '+%F %T') frontend exited, restarting in 5s" >> "$LOG"
  sleep 5
done
