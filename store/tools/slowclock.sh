# Runs on the phone, as root: the wall clock goes on at $1 thousandths of its speed, a small step at a
# time, for as long as /data/local/tmp/slowclock exists. (32-bit sums: seconds and thousandths apart.)
start=$(date +%s)
read up rest < /proc/uptime
first=${up%.*}${up#*.}
while [ -e /data/local/tmp/slowclock ]; do
  read up rest < /proc/uptime
  gone=$(( (${up%.*}${up#*.} - first) * $1 / 100 ))
  part=000$(( gone % 1000 ))
  while [ ${#part} -gt 3 ]; do part=${part#?}; done
  date @$(( start + gone / 1000 )).$part >/dev/null
  sleep 0.06
done
