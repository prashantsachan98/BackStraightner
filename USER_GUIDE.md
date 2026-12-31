# Posture Guardian - User Guide

## 🎯 Quick Start

### First Launch
1. **Grant Permissions**
   - Notification permission (Android 13+)
   - Overlay permission (required for warnings)

2. **Complete Onboarding**
   - Swipe through 5 tutorial pages
   - Learn about features and settings
   - Tap "Get Started" to begin

3. **View Dashboard**
   - See your current status
   - Check statistics
   - Monitor your streak

4. **Adjust Settings** (Optional)
   - Tap "Adjust Settings" button
   - Customize angle thresholds
   - Set check interval
   - Tap "Save Settings"

---

## 📊 Understanding the Dashboard

### Today's Summary Card
Shows your current day's posture status:

| Status | Warnings | Meaning |
|--------|----------|---------|
| 🟢 Perfect Posture! | 0 | Great job! Keep it up! |
| 🟠 Good Job! | 1-4 | Mostly good, minor issues |
| 🟠 Needs Improvement | 5-9 | Pay more attention |
| 🔴 Pay Attention! | 10+ | Serious posture issues |

### Statistics Grid
- **Total Warnings**: All-time count since installation
- **This Week**: Sum of last 7 days

### Weekly Trend Chart
- Bar chart showing daily warnings
- Monday through Sunday
- Taller bars = more warnings
- Helps identify problem days

### Time of Day Chart
- Warnings grouped by the hour they happened, with the busiest hour named
- Counts all warnings since the last statistics reset

### Streak Tracker
- **🔥 Current Streak**: Consecutive days with 0 warnings
- **🏆 Best Streak**: Your personal record
- Goal: Increase your streak!

---

## ⚙️ Settings Explained

### One-tap Calibration
- Sit upright, hold the phone the way you should be using it, then tap **Calibrate now** and stay still
- The minimum angle is set to 25° and the maximum to 10° below your holding angle (never above 50°)
- Takes effect immediately; readings below 40°, above 100°, or while moving are rejected

### Minimum Angle (Default: 20°)
- **What it is**: Lower threshold for tilt detection
- **Lower value**: More sensitive (triggers easier)
- **Higher value**: Less sensitive (triggers harder)
- **Recommendation**: Start with 20°, adjust if needed

### Maximum Angle (Default: 60°)
- **What it is**: Upper threshold for tilt detection
- **Lower value**: Narrower detection range
- **Higher value**: Wider detection range
- **Recommendation**: Start with 60°, adjust if needed

### Check Interval (Default: 30s)
- **What it is**: Time between posture checks
- **Lower value**: More frequent checks, more battery usage
- **Higher value**: Less frequent checks, better battery life
- **Range**: 1-120 seconds
- **Recommendation**: 30s for balanced monitoring

---

## 🎓 How It Works

### Detection Process
1. App checks device tilt angle every X seconds (your interval)
2. If angle is between min and max thresholds → Bad posture detected
3. Warning overlay appears on screen
4. Warning count increments
5. You straighten device → Overlay disappears
6. App continues monitoring

### Angle Explanation
```
Device Flat (0°) ────────────
                    ↓
                    ↓ 20° (Min Angle)
                    ↓
                    ↓ 45° (Example bad posture)
                    ↓
                    ↓ 60° (Max Angle)
                    ↓
Device Vertical (90°) ───────
```

If device tilt is between 20-60°, warning triggers!

---

## 💡 Tips for Best Results

### 1. Calibrate Your Settings
- Test different angles
- Find what works for your posture
- Adjust based on your desk setup

### 2. Use Appropriate Interval
- **Intensive monitoring**: 10-15 seconds
- **Balanced**: 30 seconds (recommended)
- **Battery saving**: 60+ seconds

### 3. Build Good Habits
- Check dashboard daily
- Aim for zero warnings
- Build and maintain streaks
- Review weekly trends

### 4. Understand Your Patterns
- Which days have more warnings?
- What time of day is worst?
- Are you improving over time?

---

## 🔄 Resetting Statistics

### When to Reset
- Starting fresh
- Testing settings
- New posture routine
- Clearing old data

### How to Reset
1. Go to Settings
2. Scroll to bottom
3. Tap "Reset Statistics"
4. Confirm in dialog
5. All stats cleared (settings preserved)

⚠️ **Warning**: This cannot be undone!

---

## 🎯 Setting Goals

### Beginner Goals
- ✅ Complete onboarding
- ✅ Keep warnings under 10/day
- ✅ Achieve 1-day streak
- ✅ Review dashboard daily

### Intermediate Goals
- ✅ Keep warnings under 5/day
- ✅ Achieve 7-day streak
- ✅ Identify problem patterns
- ✅ Optimize settings

### Advanced Goals
- ✅ Zero warnings per day
- ✅ Achieve 30-day streak
- ✅ Maintain perfect posture
- ✅ Beat personal best

---

## 🐛 Troubleshooting

### Warning Overlay Won't Appear
- ✅ Check overlay permission granted
- ✅ Ensure service is running
- ✅ Check notification shows "Posture Monitor Active"
- ✅ Test by tilting device

### Statistics Not Updating
- ✅ Trigger a warning to test
- ✅ Check dashboard refreshes
- ✅ Restart app if needed

### Too Many Warnings
- ✅ Increase minimum angle
- ✅ Decrease maximum angle
- ✅ Increase check interval
- ✅ Adjust device position

### Too Few Warnings
- ✅ Decrease minimum angle
- ✅ Increase maximum angle
- ✅ Decrease check interval
- ✅ Test with intentional slouching

---

## 📱 Best Practices

### Device Placement
- Keep device at comfortable viewing angle
- Avoid extreme tilts during normal use
- Position for natural posture

### Monitoring Schedule
- Enable during work hours
- Adjust interval for activity
- Use longer intervals during breaks

### Data Review
- Check dashboard daily
- Review weekly trends
- Celebrate improvements
- Adjust settings as needed

---

## 🎨 Understanding Colors

### Status Colors
- 🟢 **Green**: Good, success, achievement
- 🟠 **Orange**: Warning, attention needed
- 🔴 **Red**: Error, urgent, bad posture
- 🔵 **Teal**: Primary brand, active
- 🟣 **Purple**: Secondary accent

### Visual Indicators
- **Gradient Headers**: Section identification
- **Colored Icons**: Quick status recognition
- **Badge Colors**: Value emphasis
- **Chart Colors**: Data visualization

---

## 🔐 Privacy & Data

### What We Store
- Settings (angles, interval)
- Statistics (warnings, warnings per hour of day, streaks)
- Onboarding completion status

### What We DON'T Store
- Personal information
- Location data
- Usage patterns (beyond posture)
- Any identifiable data

### Data Location
- Stored locally on device
- Never sent to servers
- Encrypted by Android
- Cleared on app uninstall

---

## ⚡ Performance Tips

### Battery Optimization
- Use longer check intervals (60s+)
- Disable when not needed
- Monitor battery usage in settings

### App Performance
- Keep app updated
- Clear cache if slow
- Restart service if issues

---

## 🎉 Achievements to Aim For

### Milestones
- 🏅 First perfect day (0 warnings)
- 🏅 7-day streak
- 🏅 30-day streak
- 🏅 100-day streak
- 🏅 Perfect week (0 warnings all week)
- 🏅 Perfect month

### Personal Bests
- Longest streak
- Most improved week
- Lowest weekly average
- Fastest improvement

---

## 📞 Support

### Need Help?
- Review this guide
- Check onboarding tutorial again
- Test different settings
- Monitor results over time

### Feedback
- Report issues
- Suggest features
- Share success stories

---

## 🚀 Getting the Most Out of Posture Guardian

### Daily Routine
1. **Morning**: Check yesterday's stats
2. **During Day**: Monitor posture naturally
3. **Evening**: Review today's performance
4. **Weekly**: Analyze trends

### Success Strategy
1. Start with default settings
2. Monitor for a week
3. Adjust based on results
4. Build consistency
5. Celebrate improvements
6. Maintain good habits

---

## 📈 Tracking Progress

### Short-term (Daily)
- Today's warning count
- Current streak status
- Immediate feedback

### Medium-term (Weekly)
- Weekly trend chart
- Average warnings per day
- Pattern identification

### Long-term (Monthly+)
- Total warnings growth
- Best streak achievement
- Overall improvement

---

## 🎯 Final Tips

1. **Be Patient**: Building good posture takes time
2. **Be Consistent**: Use the app daily
3. **Be Honest**: Don't game the system
4. **Be Motivated**: Use streaks for encouragement
5. **Be Flexible**: Adjust settings as needed
6. **Be Proud**: Celebrate your progress!

---

## 🌟 Remember

**Posture Guardian** is a tool to help you, not judge you. The goal is gradual improvement and building healthy habits. Every day with fewer warnings is a success!

**Your health matters. Your posture matters. You've got this!** 💪
