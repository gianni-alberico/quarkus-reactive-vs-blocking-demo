#!/bin/bash

NB_APPELS=${1:-1}
URL="http://localhost:8080/api/v1/users/non-blocking-optimized/5a47eebc-8485-4df5-9c88-fd65db991679"

echo "Lancement des $NB_APPELS appels"

for i in $(seq 1 "$NB_APPELS")
do
    {
        res=$(curl -s -w "|%{http_code}" "$URL")
        
        body=${res%|*}
        code=${res##*|}
	
	current_time=$(date +"%Y-%m-%d %H:%M:%S,%3N")
	printf "%s | Appel %-3d : [HTTP %s]  | %s\n\n" "$current_time" "$i" "$code" "$body"
    } &
done
wait
