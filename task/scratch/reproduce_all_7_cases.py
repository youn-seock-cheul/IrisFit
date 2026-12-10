import math

def morning_battery(sleep_mins, deep_ratio=None):
    if sleep_mins is None:
        return 100
    duration_factor = min(max(sleep_mins, 0), 480) / 480.0
    if deep_ratio is None:
        val = round(60.0 + 40.0 * duration_factor)
    else:
        deep_factor = min(max(deep_ratio, 0.0), 1.0)
        val = round(60.0 + 32.0 * duration_factor + 8.0 * min(deep_factor / 0.2, 1.0))
    return min(max(val, 60), 100)

def activity_bonus(steps, outdoor_mins):
    step_bonus = int(max(steps, 0) / 2000)
    outdoor_bonus = int(max(outdoor_mins, 0) / 30)
    return min(step_bonus + outdoor_bonus, 10)

def calc_battery(screen_mins, weighted_mins, rest_count, minigame_count,
                 sleep_mins=None, deep_ratio=None, steps=0, outdoor=0,
                 measured=True, pose_handheld=0, pose_lying=0, pose_flat=0, pose_facedown=0,
                 is_video_game=False):
    if not measured:
        return -1, "UNMEASURED"

    init_bat = morning_battery(sleep_mins, deep_ratio)
    act_bon = activity_bonus(steps, outdoor)
    start_cap = min(init_bat + act_bon, 100)

    base_drain = weighted_mins * (1.0 / 15.0)

    eff_flat = 0 if is_video_game else pose_flat
    pose_net = (pose_facedown * 0.25) + (eff_flat * 0.15) - (pose_handheld * 0.25) - (pose_lying * 0.50)

    net_screen_impact = pose_net - base_drain

    base_score = max(start_cap + net_screen_impact, 0.0)
    rest_rec = min(rest_count * 12, 200)
    game_rec = min(minigame_count * 20, 200)

    final_score = min(base_score + rest_rec + game_rec, 100.0)
    final_int = min(max(round(final_score), 0), 100)

    status = "OPTIMAL" if final_int >= 85 else ("CAUTION" if final_int >= 65 else ("WARNING" if final_int >= 45 else "DANGER"))
    return final_int, status

cases = [
    ("Case A: 수면 충분(8h) + 사용 10m", 10, 10, 0, 0, 480, 0.20, 0, 0, True, 10, False),
    ("Case B: 수면 부족(4h) + 사용 10m", 10, 10, 0, 0, 240, None, 0, 0, True, 10, False),
    ("Case C: 수면 충분(8h) + YouTube 180m (1.25x)", 180, 225, 0, 0, 480, 0.20, 0, 0, True, 180, True),
    ("Case D: 수면 충분(8h) + 게임 240m 야간 (1.5625x)", 240, 375, 0, 0, 480, 0.20, 0, 0, True, 240, True),
    ("Case E: 짧은 사용 10m x 12회 (120m)", 120, 120, 0, 0, None, None, 0, 0, True, 120, False),
    ("Case F: 2h 사용 + 휴식 2회", 120, 120, 2, 0, None, None, 0, 0, True, 120, False),
    ("Case G: UsageStats 권한 거부", 0, 0, 0, 0, None, None, 0, 0, False, 0, False),
]

print(f"{'Case Name':<45} | {'Release (PoseDelta Excluded)':<28} | {'Experimental (PoseDelta Included)':<28}")
print("-" * 110)

for name, sm, wm, rc, gc, sleep, deep, st, out, meas, pose_h, is_vg in cases:
    # Release mode: pose_handheld = 0
    score_rel, stat_rel = calc_battery(sm, wm, rc, gc, sleep, deep, st, out, meas, 0, 0, 0, 0, is_vg)
    # Experimental mode: pose_handheld = pose_h
    score_exp, stat_exp = calc_battery(sm, wm, rc, gc, sleep, deep, st, out, meas, pose_h, 0, 0, 0, is_vg)

    str_rel = f"{score_rel}% ({stat_rel})" if score_rel >= 0 else "-1% (UNMEASURED)"
    str_exp = f"{score_exp}% ({stat_exp})" if score_exp >= 0 else "-1% (UNMEASURED)"

    print(f"{name:<45} | {str_rel:<28} | {str_exp:<28}")
