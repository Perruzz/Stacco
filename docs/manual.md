# Stacco · User manual

[Italiano](manuale.md) · [Project page](../README.md) · [Privacy](privacy.md#stacco--privacy-policy)

Stacco keeps count of your working hours: when you came in, how long your break was, when you can leave, how much time is in your hour bank. In a hurry? Chapters 1 to 3 are enough for every day. The others are there when you need them.

1. [Install](#1-install)
2. [Set up](#2-set-up)
3. [Stamp](#3-stamp)
4. [How the hours are counted](#4-how-the-hours-are-counted)
5. [Calendar](#5-calendar)
6. [Hour bank](#6-hour-bank)
7. [Vacation and leave](#7-vacation-and-leave)
8. [Shift work](#8-shift-work)
9. [On-call duty](#9-on-call-duty)
10. [Notifications, widget and shortcuts](#10-notifications-widget-and-shortcuts)
11. [Your company's rules](#11-your-companys-rules)
12. [Backup, new phone, updates](#12-backup-new-phone-updates)
13. [If something is off](#13-if-something-is-off)

## 1. Install

1. Open this page on your phone and download **[Stacco.apk](https://github.com/Perruzz/Stacco/releases/latest/download/Stacco.apk)**.
2. Open the file. If Android asks, allow installs from this source.
3. Open Stacco.

It needs Android 8.0 or later.

## 2. Set up

The first time, Stacco asks one question a page, twelve in all: name, fixed hours or shifts, hours, days, break, hour bank, vacation, remote work, on-call duty, notifications.

- Every page already has a sensible answer. If it suits you, tap **Next**.
- Numbers not at hand? Go on anyway: everything can be changed later in **Settings**.
- Have a backup? On the first page tap **I have a backup: restore it**.
- On the last question allow **Notifications**. For a reminder to the minute, allow **Alarms & reminders** too.

## 3. Stamp

<p align="center">
  <img src="screenshots/en/today.webp" width="30%" alt="Today: 1 hour and 29 minutes to go, you leave at 17:07">
  <img src="screenshots/en/dial.webp" width="30%" alt="The bezel turned by 15 minutes: leaving at 15:52 takes 1 hour and 15 from the hour bank">
  <img src="screenshots/en/done.webp" width="30%" alt="Day done: 8 hours and 23 minutes, 23 minutes to the hour bank">
</p>

**Stamp now.** Tap the centre of the dial. The button already knows where you are in the day: *Clock in*, *Start lunch break*, *Back from break*, *Clock out*.

**Stamp another time.** Did you badge in a few minutes ago? Turn the bezel, or use **−** and **+**: one click is one minute. The big number shows what would change, for example when you would leave. When it is right, tap the centre. If you leave it alone for 10 seconds, the bezel goes back to the current time.

**Correct.** Just stamped? Tap **Undo**. Later on, tap the time under **Badge stamps** and pick the right one.

**Skip the break.** Tap **Leave without a break**.

What the ring says:

| Colour | Meaning |
| --- | --- |
| Green | Time worked |
| Sand | The break |
| Sun (moon at night) | You, now. When it is back at the top, you can leave |
| Golden second lap | Extra minutes, past your time: a full lap is an hour, and from the second hour it gets wider |
| Red lap, the other way round | Once the day is over, the minutes missing: same scale |

Under the dial, choose which exit you want to see: **Standard**, or **With hour bank**, that is how early you can go using the hours you have put aside.

**Forgot to clock out?** The next day *Today* points it out and suggests the most likely time. Until you add it, that day stays out of the hour bank.

## 4. How the hours are counted

| Item | How it works | Example |
| --- | --- | --- |
| **Exit** | entry + hours due + counted break | 08:37 + 8h + 30m = **17:07** |
| **Counted break** | the longer of the one taken and the minimum | 20m taken, 30m minimum: **30** are counted |
| **Break not stamped** | the minimum is taken off, except on days of up to 6 hours | a 4h Friday: nothing is taken off |
| **Balance of the day** | hours worked − hours due | 8h 20m − 8h = **+20m** |
| **Exit with the hour bank** | exit − balance, never below the minimum hours | balance +3h 10m, 8h due, 7h minimum: **1h earlier** |
| **Negative balance** | exit + what is missing | it also tells you how much to recover a day until the end of the month |
| **Leave** | lowers the hours due; anything beyond goes to the hour bank | 8h with 2h of leave, 6h 03m worked: **+3m** |
| **Rounding** | rounded times are counted, the real ones stay written | entry 08:07: *counted as 08:15* |

## 5. Calendar

<p align="center">
  <img src="screenshots/en/calendar.webp" width="30%" alt="December, with rings and coloured ribbons">
  <img src="screenshots/en/day.webp" width="30%" alt="The sheet of a day: stamps, leave, day type">
  <img src="screenshots/en/select.webp" width="30%" alt="Four days selected, about to become vacation">
</p>

**Read the month.** A ring is a day at the office: full when you worked the hours due, with the minutes gained or lost under it. The golden arc around it is the extra time: a full lap is an hour, and from the second hour it gets wider. The red arc, the other way round, is the time missing, on the same scale: a single minute short leaves the ring open. A coloured ribbon is another kind of day: remote work, business trip, vacation, sick leave, holiday.

**One day.** Tap it to correct its stamps, add leave or a note, change the kind of day.

**Several days.** Press a day and drag, or tap **Select several days**. Then choose *Vacation*, *Remote work*, *Business trip*… Weekends and holidays stay free. Changed your mind? Tap **Undo**.

**Remote work and trips.** Nothing to stamp: the day counts as worked and the hour bank stays still. Under the calendar you see how many remote days you have left.

**Days without a badge.** On *Today*, where the dial would be, there is a small scene that changes with the day and the hour. Touch it. Then try holding it.

**Export.** In the summary of the month tap **CSV**: one line a day with stamps, break, hours worked and balance, plus the totals. It opens in Excel, Numbers and Google Sheets.

## 6. Hour bank

<p align="center">
  <img src="screenshots/en/bank.webp" width="30%" alt="Hour bank: a balance of 3 hours and 10 minutes, chart and deadlines">
  <img src="screenshots/en/bank2.webp" width="30%" alt="Vacation available and the movements of the month">
</p>

**The balance** is the big number. Stacco works it out from scratch every time, from all your days: correct a time from a month ago and everything follows.

**The chart** goes from the start of the expiry period to today. If hours expire every quarter, on 24 December it starts from 1 October, and on 1 January it starts again from zero. If they never expire, it shows the last 12 months. Slide a finger on it: the big number turns into the balance of that day.

| To… | Tap |
| --- | --- |
| start from the balance your company shows | **Set balance** |
| add or remove hours, such as approved overtime | **Adjust** |
| see where every minute comes from | **Movements**, further down |

**Deadlines.** If your hours expire, here you read how many, when, and how many office days it takes to use them. The reminder comes in time, because it depends on how many hours you have.

> Example: it is 14 November and you have 5h that expire on 31 December. With 8h a day and a 7h minimum you can leave at most 1h early, so you need 5 office days. With an extra notice of 3 days, the reminder comes when 8 are left.

## 7. Vacation and leave

1. In **Settings › Vacation and leave** enter your vacation hours for the year.
2. Starting halfway through the year? In **Hour bank** tap **Set balance** on the vacation card and copy the number from your payslip.
3. Mark your vacation on the Calendar. Each day takes the hours of that day; holidays cost nothing.
4. For a few hours of leave, open the day, tap **Leave hours** and choose how many.

In **Hour bank** you see the hours available today, taken, planned and left. What is left moves to the new year, unless you turn that off.

## 8. Shift work

<p align="center">
  <img src="screenshots/en/plan.webp" width="30%" alt="Planning shifts: the night shift picked and the days assigned">
  <img src="screenshots/en/night.webp" width="30%" alt="A night shift under way, with the moon on the ring">
</p>

1. In **Settings › Working hours** choose **Shifts**.
2. *Morning 07–14*, *Afternoon 14–21* and *Night 21–07* are already there. Tap them to change name, times, colour and break, or add your own.
3. Open the **Calendar**, pick a shift and tap the days. To finish, tap the shift again.

A night shift stays one single day: clock out the morning after and it ends up in the right shift. The reminder comes 30 minutes before the start.

## 9. On-call duty

<p align="center">
  <img src="screenshots/en/oncall.webp" width="30%" alt="An intervention running for 27 minutes">
</p>

It is off until you turn it on in **Settings › On call**.

1. Mark your on-call days on the Calendar, weekends and holidays included.
2. On those days *Today* shows **Start intervention**. The timer runs on the lock screen too.
3. Tap **Stop** when you are done. You can add or correct an intervention later, from the sheet of the day.

How they are counted:

- every intervention is credited by the quarter hour, rounded up: 32 minutes become 45;
- the hours go to a balance of their own, **Intervention recovery**, which touches neither the hour bank nor your vacation;
- you take them in blocks of 30 minutes, up to a whole day, from the sheet of the day;
- they expire at the end of the second month after: an intervention in November expires on 31 January. Stacco warns you first.

## 10. Notifications, widget and shortcuts

<p align="center">
  <img src="screenshots/en/outside.webp" width="82%" alt="The widget, the Quick Settings tile and the notification with the countdown">
</p>

| What | How to turn it on |
| --- | --- |
| **Leave reminder**, at your exit time or 5, 10, 15 minutes before | Settings › Notifications |
| **Countdown** in a notification, on the lock screen too, with the button to stamp | Settings › Notifications |
| **Widget** with exit, balance and button | press and hold the home screen › Widgets › Stacco |
| **Stamp** tile in the Quick Settings | edit the tiles and drag *Stamp* in |
| **Stamp now** without opening the app | press and hold Stacco's icon |

A double tap does not stamp twice. On remote, trip, vacation and sick days the quick buttons do not stamp.

**Alarms & reminders.** With this permission reminders come to the minute and the bar of the notification moves every minute. Without it, reminders come at most 2 minutes early and the bar moves every 10 minutes.

## 11. Your company's rules

They are all in **Settings**.

| Item | Where | What it does |
| --- | --- | --- |
| How you work | Working hours | Fixed hours or shifts |
| Daily hours | Working hours | How long a regular day is |
| Minimum hours | Working hours | You never go below these, not even with the hour bank |
| Hours per weekday | Working hours | Short Fridays, part-time weeks |
| Public holidays | Working hours | Italy or Brazil |
| Patron saint's day | Working hours | The local holiday of the town you work in |
| Minimum break | Break and rounding | A shorter break still counts as this long |
| Rounding | Break and rounding | 5 to 30 minutes, up, down or to the nearest, with a tolerance |
| Positive balance expiry | Hour bank | Never, every month, quarter, year… |
| Negative must be recovered | Hour bank | The month cannot close below zero |
| Extra alert notice | Hour bank | How many spare office days you want |
| Days allowed | Remote work | Per month or per week |

**New contract?** Edit your schedule: Stacco asks from when it applies. Earlier days keep being counted with the rules of their time, so the balance does not move. Past versions are in **Schedule history**.

## 12. Backup, new phone, updates

**Backup.** In **Settings › Data** tap **Export backup** and choose where to save the file.

**New phone.** Install Stacco, tap **I have a backup: restore it** on the first page and pick the file.

**Updates.** Once a day Stacco checks for a new version and tells you. Download it and install it over the old one: your data stays. You can turn the check off in **Settings › Notifications**.

**Start over.** In **Settings › Data** press and hold **Hold to erase everything**. It cannot be undone.

## 13. If something is off

| What happens | What to do |
| --- | --- |
| The reminder comes a little early | Settings › Notifications: allow **Alarms & reminders** |
| No reminders at all | Settings › Notifications: tap **Enable notifications** |
| A day is missing from the balance | A time is missing. Open it from **Hour bank**, under *Days left out of the balance* |
| The balance is not the company's | **Hour bank › Set balance** and enter today's |
| The notification will not go away | Clock out, or turn it off in Settings › Notifications › **Countdown** |
| Animations bother you | Android › Accessibility › **Remove animations**: Stacco keeps still |
| The text is too small | Make Android's font larger: Stacco adapts |

Still stuck? Open an [issue](https://github.com/Perruzz/Stacco/issues).

---

Stacco is free and open source. In the GitHub version, at most once every three weeks, *Today* shows a small card to [buy me a coffee](https://buymeacoffee.com/peruzz): you can hide it for good.
