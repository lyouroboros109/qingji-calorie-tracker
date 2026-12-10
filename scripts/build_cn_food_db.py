#!/usr/bin/env python3
"""
Builds compact offline Chinese food database (app/src/main/assets/cn_food_db.json)
from Sanotsu/china-food-composition-data (China Food Composition Tables, 6th Ed.)
plus curated everyday cooked Chinese dishes with natural portion hints.
"""
import io
import json
import os
import re
import urllib.request
import zipfile

REPO_ZIP_URL = "https://github.com/Sanotsu/china-food-composition-data/archive/refs/heads/main.zip"
OUTPUT_PATH = os.path.join("app", "src", "main", "assets", "cn_food_db.json")

# Map raw table category prefixes to 7 clean UI categories
def map_category(filename: str) -> str:
    base = os.path.basename(filename)
    if any(k in base for k in ["谷类", "薯类", "淀粉"]):
        return "主食谷物"
    if any(k in base for k in ["蔬菜", "菌藻"]):
        return "蔬菜菌藻"
    if "水果" in base:
        return "水果"
    if any(k in base for k in ["畜肉", "禽肉", "蛋类", "鱼虾蟹贝"]):
        return "肉蛋水产"
    if any(k in base for k in ["干豆", "乳类", "坚果"]):
        return "豆奶坚果"
    if any(k in base for k in ["速食", "小吃", "甜饼", "糕点", "糖果", "饮料", "酒", "油脂", "调味"]):
        return "零食饮品"
    return "常见中餐"

def parse_float(val) -> float:
    if val is None:
        return 0.0
    s = str(val).strip()
    if not s or s in ("—", "-", "Tr", "tr", "…", "N", "NA", "null"):
        return 0.0
    m = re.search(r"-?\d+(?:\.\d+)?", s)
    return float(m.group(0)) if m else 0.0

def default_unit_for(category: str, name: str) -> tuple[str, int]:
    if any(k in name for k in ["米饭", "糙米饭", "杂粮饭"]):
        return ("碗", 180)
    if any(k in name for k in ["粥", "面条", "拉面", "牛肉面", "小面", "热干面", "河粉", "米线", "螺蛳粉", "酸辣粉", "馄饨", "汤"]):
        return ("碗", 300)
    if any(k in name for k in ["馒头", "花卷", "包子", "肉包", "菜包", "烧饼", "玉米", "红薯"]):
        return ("个", 100)
    if any(k in name for k in ["鸡蛋", "荷包蛋", "茶叶蛋", "水煮蛋", "鸭蛋"]):
        return ("个", 55)
    if any(k in name for k in ["牛奶", "酸奶", "豆浆", "咖啡", "拿铁", "美式", "茶", "可乐", "果汁", "饮"]):
        return ("杯", 250)
    if any(k in name for k in ["油", "酱", "醋", "糖", "蜂蜜", "沙拉酱"]):
        return ("瓷勺", 10)
    if category == "水果":
        return ("个/份", 150)
    if category == "蔬菜菌藻":
        return ("盘/拳", 150)
    if category == "肉蛋水产":
        return ("掌心", 100)
    if category == "常见中餐":
        return ("半盘", 150)
    if category == "豆奶坚果":
        return ("把/份", 30)
    return ("份", 100)

# Curated everyday Chinese dishes & high-frequency foods (per 100g, based on China Food Composition / standard recipes)
CURATED_DISHES = [
    ("白米饭（熟）", "主食谷物", 116, 25.9, 2.6, 0.3, "碗", 180),
    ("糙米饭（熟）", "主食谷物", 111, 23.0, 2.6, 0.9, "碗", 180),
    ("杂粮饭（熟）", "主食谷物", 114, 24.2, 3.1, 0.6, "碗", 180),
    ("馒头（熟）", "主食谷物", 223, 47.0, 7.0, 1.1, "个", 100),
    ("花卷（熟）", "主食谷物", 214, 45.2, 6.4, 1.0, "个", 80),
    ("全麦吐司面包", "主食谷物", 246, 44.5, 9.5, 3.5, "片", 40),
    ("煮玉米（鲜）", "主食谷物", 112, 22.8, 4.0, 1.2, "根", 160),
    ("烤红薯", "主食谷物", 102, 24.0, 1.4, 0.2, "个", 180),
    ("白米粥", "主食谷物", 46, 9.9, 1.1, 0.3, "碗", 280),
    ("小米粥", "主食谷物", 46, 8.4, 1.4, 0.7, "碗", 280),
    ("皮蛋瘦肉粥", "常见中餐", 68, 9.5, 3.8, 1.6, "碗", 320),
    ("水煮蛋", "肉蛋水产", 143, 1.3, 12.6, 9.5, "个", 55),
    ("茶叶蛋", "肉蛋水产", 148, 1.8, 12.8, 9.8, "个", 55),
    ("煎荷包蛋", "常见中餐", 196, 1.5, 13.0, 15.2, "个", 60),
    ("水煮鸡胸肉", "肉蛋水产", 133, 0.0, 24.6, 3.0, "掌心", 100),
    ("卤鸡腿（去皮）", "常见中餐", 158, 2.2, 23.0, 6.2, "个", 120),
    ("卤鸡腿（带皮）", "常见中餐", 215, 3.0, 21.0, 13.2, "个", 130),
    ("番茄炒蛋", "常见中餐", 118, 5.2, 6.5, 8.1, "半盘", 150),
    ("青椒肉丝", "常见中餐", 148, 5.8, 11.5, 8.9, "半盘", 150),
    ("鱼香肉丝", "常见中餐", 168, 10.5, 9.8, 9.8, "半盘", 150),
    ("宫保鸡丁", "常见中餐", 176, 8.4, 13.2, 10.2, "半盘", 150),
    ("麻婆豆腐", "常见中餐", 126, 4.8, 7.6, 8.5, "半盘", 150),
    ("红烧肉", "常见中餐", 345, 7.2, 14.5, 29.0, "块/份", 100),
    ("回锅肉", "常见中餐", 295, 5.5, 13.0, 24.5, "半盘", 150),
    ("糖醋里脊", "常见中餐", 248, 20.5, 13.5, 12.6, "半盘", 150),
    ("水煮肉片", "常见中餐", 185, 4.5, 14.0, 12.5, "半盘", 180),
    ("酸菜鱼（鱼片为主）", "常见中餐", 138, 2.8, 15.2, 7.2, "碗/份", 200),
    ("清炒生菜", "常见中餐", 58, 2.5, 1.5, 4.8, "半盘", 150),
    ("蒜蓉西兰花", "常见中餐", 69, 4.8, 3.8, 4.0, "半盘", 150),
    ("清炒土豆丝", "常见中餐", 122, 15.2, 2.0, 6.0, "半盘", 150),
    ("地三鲜", "常见中餐", 152, 11.5, 2.2, 11.0, "半盘", 150),
    ("红烧茄子", "常见中餐", 135, 9.2, 1.8, 10.2, "半盘", 150),
    ("手撕包菜", "常见中餐", 78, 5.2, 1.8, 5.6, "半盘", 150),
    ("黄焖鸡米饭（连饭）", "常见中餐", 142, 18.0, 8.5, 4.0, "份", 450),
    ("台湾卤肉饭", "常见中餐", 182, 22.0, 7.2, 7.3, "碗", 350),
    ("蛋炒饭", "常见中餐", 178, 25.5, 5.2, 6.2, "碗", 280),
    ("扬州炒饭", "常见中餐", 186, 26.0, 6.4, 6.4, "碗", 300),
    ("盖浇饭（常规均值）", "常见中餐", 155, 21.5, 6.8, 4.6, "份", 420),
    ("兰州牛肉面（含面汤）", "常见中餐", 118, 19.0, 5.2, 2.3, "碗", 450),
    ("武汉热干面", "常见中餐", 215, 31.0, 6.8, 7.2, "碗", 300),
    ("重庆小面", "常见中餐", 142, 21.0, 4.5, 4.5, "碗", 380),
    ("干炒牛河", "常见中餐", 195, 23.0, 7.8, 8.0, "盘", 320),
    ("螺蛳粉（常规含配料）", "常见中餐", 135, 21.5, 4.0, 3.8, "碗", 480),
    ("麻辣烫（微辣常规素荤均衡）", "常见中餐", 98, 9.5, 6.2, 4.0, "碗", 450),
    ("鲜肉大包", "常见中餐", 227, 32.0, 8.5, 7.2, "个", 100),
    ("香菇青菜包", "常见中餐", 186, 34.5, 5.8, 2.8, "个", 90),
    ("猪肉白菜水饺（煮）", "常见中餐", 198, 25.0, 8.6, 7.0, "个", 22),
    ("鲜肉小馄饨（带汤）", "常见中餐", 105, 13.0, 5.5, 3.4, "碗", 300),
    ("煎饼果子（加蛋薄脆）", "常见中餐", 242, 31.0, 8.2, 9.5, "套", 230),
    ("手抓饼（加蛋生菜）", "常见中餐", 285, 30.5, 8.5, 14.5, "个", 170),
    ("炸油条", "常见中餐", 388, 51.0, 6.9, 17.6, "根", 65),
    ("豆浆（无糖）", "豆奶坚果", 31, 1.8, 3.0, 1.4, "杯", 300),
    ("豆浆（微甜）", "豆奶坚果", 48, 6.2, 2.8, 1.3, "杯", 300),
    ("珍珠奶茶（全糖）", "零食饮品", 82, 15.0, 0.8, 2.2, "杯(500ml)", 500),
    ("珍珠奶茶（三分糖）", "零食饮品", 56, 9.0, 0.8, 1.8, "杯(500ml)", 500),
    ("拿铁咖啡（无糖）", "零食饮品", 42, 3.6, 2.2, 2.0, "杯", 350),
    ("冰美式咖啡（无糖）", "零食饮品", 2, 0.3, 0.1, 0.0, "杯", 350),
    ("可乐（常规含糖）", "零食饮品", 43, 10.6, 0.0, 0.0, "罐(330ml)", 330),
    ("无糖可乐", "零食饮品", 0, 0.0, 0.0, 0.0, "罐(330ml)", 330),
    ("麦辣鸡腿堡", "零食饮品", 252, 25.5, 13.5, 10.8, "个", 200),
    ("轻食鸡胸肉沙拉（油醋汁）", "常见中餐", 92, 6.5, 10.5, 2.8, "份", 300),
    ("无糖希腊酸奶", "豆奶坚果", 64, 4.0, 8.5, 1.5, "杯", 150),
    ("纯牛奶（全脂）", "豆奶坚果", 65, 4.9, 3.3, 3.6, "盒", 250),
    ("全麦苏打饼干", "零食饮品", 425, 67.0, 9.5, 13.0, "小包", 35),
    ("烤鸡翅（奥尔良风味）", "常见中餐", 225, 6.5, 19.5, 13.5, "对/2个", 90),
]

def main():
    print("Downloading China Food Composition v6 archive...")
    req = urllib.request.Request(REPO_ZIP_URL, headers={"User-Agent": "qingji-builder"})
    raw_zip = urllib.request.urlopen(req, timeout=45).read()
    print(f"Downloaded {len(raw_zip)/1024/1024:.2f} MB")

    items = []
    seen_names = set()

    # 1. Put curated high-frequency dishes FIRST so search ranks everyday dishes prominently
    for idx, (name, cat, kcal, carb, prot, fat, unit_lbl, unit_g) in enumerate(CURATED_DISHES, start=1):
        items.append({
            "id": f"curated_{idx}",
            "n": name,
            "c": cat,
            "k": int(round(kcal)),
            "ch": round(carb, 1),
            "p": round(prot, 1),
            "f": round(fat, 1),
            "ul": unit_lbl,
            "ug": unit_g,
        })
        seen_names.add(name)

    # 2. Merge all 61 official China Food Composition v6 tables
    with zipfile.ZipFile(io.BytesIO(raw_zip)) as zf:
        target_files = sorted(
            n for n in zf.namelist()
            if "json_data_v3_20260825_qwen38max_kimi_k3_fixed/merged_" in n and n.endswith(".json")
        )
        print(f"Found {len(target_files)} category JSON files")
        for fname in target_files:
            cat = map_category(fname)
            try:
                rows = json.loads(zf.read(fname).decode("utf-8"))
            except Exception as exc:
                print(f"Skipping {fname}: {exc}")
                continue
            if not isinstance(rows, list):
                continue
            for r in rows:
                if not isinstance(r, dict):
                    continue
                name = str(r.get("foodName", "")).strip()
                if not name or name in seen_names:
                    continue
                kcal = parse_float(r.get("energyKCal"))
                if kcal <= 0:
                    kj = parse_float(r.get("energyKJ"))
                    kcal = kj / 4.184 if kj > 0 else 0.0
                carb = parse_float(r.get("CHO"))
                prot = parse_float(r.get("protein"))
                fat = parse_float(r.get("fat"))
                if kcal <= 0 and carb <= 0 and prot <= 0 and fat <= 0:
                    continue
                code = str(r.get("foodCode", "")).strip() or f"cf_{len(items)}"
                unit_lbl, unit_g = default_unit_for(cat, name)
                items.append({
                    "id": code,
                    "n": name,
                    "c": cat,
                    "k": int(round(kcal)),
                    "ch": round(carb, 1),
                    "p": round(prot, 1),
                    "f": round(fat, 1),
                    "ul": unit_lbl,
                    "ug": unit_g,
                })
                seen_names.add(name)

    os.makedirs(os.path.dirname(OUTPUT_PATH), exist_ok=True)
    with open(OUTPUT_PATH, "w", encoding="utf-8") as f:
        json.dump(items, f, ensure_ascii=False, separators=(",", ":"))

    size_kb = os.path.getsize(OUTPUT_PATH) / 1024.0
    cats = {}
    for it in items:
        cats[it["c"]] = cats.get(it["c"], 0) + 1
    print(f"Wrote {len(items)} foods to {OUTPUT_PATH} ({size_kb:.1f} KB)")
    print("Category distribution:", cats)

if __name__ == "__main__":
    main()
