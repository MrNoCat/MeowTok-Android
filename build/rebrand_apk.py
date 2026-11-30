#!/usr/bin/env python3
"""
MeowTok Android APK Rebrander (by @m3owmeres)
Operates on a REAndroid/APKEditor `-t json -dex` decoded directory:
  1. Renames the launcher app label to "MeowTok" across all locales.
  2. Replaces the launcher icon & roundIcon (both raster PNG/WebP and Android 8+ Adaptive Icons)
     with the exact iOS MeowTok sleeping-cat icon (`build/appicon.png`).
"""
import json
import os
import sys
from pathlib import Path
from PIL import Image


def parse_res_id(val):
    if isinstance(val, int):
        return val if val >= 0x7F000000 else None
    if isinstance(val, str):
        s = val.strip()
        if s.startswith("@0x"):
            s = s[1:]
        if s.startswith("0x") or s.startswith("0X"):
            try:
                v = int(s, 16)
                return v if v >= 0x7F000000 else None
            except ValueError:
                return None
    return None


def walk_manifest_attrs(node, out_labels, out_icons):
    if isinstance(node, dict):
        tag = node.get("name", "")
        attrs = node.get("attributes") or []
        is_target_tag = tag in ("application", "activity", "activity-alias")
        # For activities, only touch launcher ones or application itself
        if tag in ("activity", "activity-alias"):
            raw = json.dumps(node, ensure_ascii=False)
            if "android.intent.category.LAUNCHER" not in raw:
                is_target_tag = False

        if is_target_tag and isinstance(attrs, list):
            for a in attrs:
                if not isinstance(a, dict):
                    continue
                aname = a.get("name", "")
                aid = a.get("id")
                vtype = str(a.get("value_type", "")).upper()
                data = a.get("data")
                if aname == "label" or aid == 0x01010001:
                    rid = parse_res_id(data)
                    if rid is not None:
                        out_labels.add(rid)
                    elif vtype == "STRING" or isinstance(data, str):
                        a["data"] = "MeowTok"
                elif aname in ("icon", "roundIcon") or aid in (0x01010002, 0x0101052C):
                    rid = parse_res_id(data)
                    if rid is not None:
                        out_icons.add(rid)

        for v in node.values():
            walk_manifest_attrs(v, out_labels, out_icons)
    elif isinstance(node, list):
        for item in node:
            walk_manifest_attrs(item, out_labels, out_icons)


def find_icon_refs_in_xml_json(obj, out_ids):
    if isinstance(obj, dict):
        for a in (obj.get("attributes") or []):
            if isinstance(a, dict):
                rid = parse_res_id(a.get("data"))
                if rid is not None:
                    out_ids.add(rid)
        for v in obj.values():
            find_icon_refs_in_xml_json(v, out_ids)
    elif isinstance(obj, list):
        for item in obj:
            find_icon_refs_in_xml_json(item, out_ids)


def overwrite_image(dst_path: Path, src_icon: Image.Image, pad_adaptive: bool = False):
    try:
        with Image.open(dst_path) as orig:
            w, h = orig.size
            fmt = (orig.format or "").upper()
    except Exception:
        w, h = 192, 192
        fmt = "WEBP" if dst_path.suffix.lower() == ".webp" else "PNG"

    if w < 32 or h < 32:
        w, h = 192, 192

    if pad_adaptive:
        # Adaptive icon foreground: safe zone is central 66% (with gentle bleed to 76% so no seams show)
        canvas = Image.new("RGBA", (w, h), (42, 26, 74, 255))
        inner_w = int(w * 0.76)
        inner_h = int(h * 0.76)
        resized = src_icon.resize((inner_w, inner_h), Image.LANCZOS)
        canvas.paste(resized, ((w - inner_w) // 2, (h - inner_h) // 2), resized)
        out_img = canvas
    else:
        out_img = src_icon.resize((w, h), Image.LANCZOS)

    ext = dst_path.suffix.lower()
    if ext == ".webp" or fmt == "WEBP":
        out_img.save(dst_path, format="WEBP", quality=95)
    elif ext in (".jpg", ".jpeg") or fmt == "JPEG":
        out_img.convert("RGB").save(dst_path, format="JPEG", quality=95)
    else:
        out_img.save(dst_path, format="PNG", optimize=True)


def entry_matches_ids(entry, id_set):
    if not isinstance(entry, dict):
        return False
    eid = entry.get("id")
    if isinstance(eid, int) and eid in id_set:
        return True
    if isinstance(eid, str):
        rid = parse_res_id(eid)
        if rid in id_set:
            return True
    return False


def main():
    if len(sys.argv) < 3:
        print("Usage: rebrand_apk.py <decoded_dir> <appicon.png>")
        sys.exit(1)

    dec_dir = Path(sys.argv[1])
    icon_src_path = Path(sys.argv[2])
    root_dir = dec_dir / "root"
    res_dir = dec_dir / "resources"

    src_icon = Image.open(icon_src_path).convert("RGBA")

    manifest_path = dec_dir / "AndroidManifest.xml.json"
    if not manifest_path.exists():
        print(f"ERROR: {manifest_path} not found!")
        sys.exit(1)

    manifest = json.loads(manifest_path.read_text(encoding="utf-8"))
    label_ids = set()
    icon_ids = set()
    walk_manifest_attrs(manifest, label_ids, icon_ids)
    manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"[rebrand] label_ids={[hex(x) for x in label_ids]} icon_ids={[hex(x) for x in icon_ids]}")

    # Build index of all resource JSON files under dec_dir/resources
    label_updates = 0
    raster_icon_paths = {}   # res_id -> list of (json_file, entry_ref, rel_path)
    xml_icon_entries = []    # (json_file, entry_index, entries_list, res_id, rel_path)
    all_res_files = list(res_dir.rglob("*.json"))

    # Pass 1: Update app label strings & discover launcher icon files
    for jf in all_res_files:
        if jf.name in ("package-info.json", "res-files.json", "public.json", "archive-info.json", "uncompressed-files.json"):
            continue
        try:
            data = json.loads(jf.read_text(encoding="utf-8"))
        except Exception:
            continue

        modified = False
        entries = data if isinstance(data, list) else (data.get("entries") if isinstance(data, dict) else None)
        if not isinstance(entries, list):
            continue

        for idx, e in enumerate(entries):
            if not isinstance(e, dict):
                continue
            eid = parse_res_id(e.get("id"))
            if eid is None:
                continue

            # Rename app label across ALL locales
            if eid in label_ids:
                if "value" in e and isinstance(e["value"], str):
                    e["value"] = "MeowTok"
                    modified = True
                    label_updates += 1
                elif "data" in e and isinstance(e["data"], str):
                    e["data"] = "MeowTok"
                    modified = True
                    label_updates += 1

            # Track icon paths
            if eid in icon_ids:
                val = e.get("value") if isinstance(e.get("value"), str) else (e.get("data") if isinstance(e.get("data"), str) else "")
                if val.startswith("res/") or "/" in val:
                    low = val.lower()
                    if low.endswith((".png", ".webp", ".jpg", ".jpeg")):
                        raster_icon_paths.setdefault(eid, []).append((jf, e, val))
                    elif low.endswith(".xml"):
                        xml_icon_entries.append((jf, idx, entries, eid, val))

        if modified:
            jf.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")

    print(f"[rebrand] Updated {label_updates} app label string entries -> 'MeowTok'")

    # Pass 2: Replace raster icon files
    replaced_images = set()
    for eid, items in raster_icon_paths.items():
        for _, _, rel_path in items:
            full = root_dir / rel_path
            if full.exists() and str(full) not in replaced_images:
                overwrite_image(full, src_icon, pad_adaptive=False)
                replaced_images.add(str(full))
                print(f"[rebrand] Replaced raster icon: {rel_path}")

    # Pass 3: Handle Adaptive Icon XMLs (Android 8-16!)
    # If an icon res_id ALSO has raster PNG/WebP variants, point the anydpi-v26 XML entry
    # directly to the highest-res raster PNG/WebP (so Android wraps our exact full-bleed cat icon
    # cleanly without the vector TikTok note on top!).
    # Otherwise, inspect the XML's <foreground>/<background> drawable references and replace them too.
    child_drawable_ids = set()
    patched_xml_files = {}

    for jf, idx, entries, eid, rel_path in xml_icon_entries:
        best_raster = None
        if eid in raster_icon_paths and raster_icon_paths[eid]:
            # Pick largest existing raster file for this icon ID
            best_size = -1
            for _, _, rpath in raster_icon_paths[eid]:
                fp = root_dir / rpath
                if fp.exists():
                    try:
                        sz = fp.stat().st_size
                        if sz > best_size:
                            best_size = sz
                            best_raster = rpath
                    except Exception:
                        best_raster = rpath

        if best_raster:
            # Point the adaptive-icon config entry directly to our replaced high-res cat raster file!
            data = patched_xml_files.get(jf)
            if data is None:
                data = json.loads(jf.read_text(encoding="utf-8"))
                patched_xml_files[jf] = data
            d_entries = data if isinstance(data, list) else data.get("entries", [])
            if idx < len(d_entries) and isinstance(d_entries[idx], dict):
                if "value" in d_entries[idx]:
                    d_entries[idx]["value"] = best_raster
                elif "data" in d_entries[idx]:
                    d_entries[idx]["data"] = best_raster
                print(f"[rebrand] Redirected adaptive XML {rel_path} ({hex(eid)}) -> {best_raster}")
        else:
            # No raster fallback for this ID — inspect the XML JSON to find foreground/background drawables
            xml_json_candidates = [
                dec_dir / (rel_path + ".json"),
                res_dir / "package_1" / (rel_path + ".json"),
                root_dir / (rel_path + ".json"),
            ]
            for xc in xml_json_candidates:
                if xc.exists():
                    try:
                        xobj = json.loads(xc.read_text(encoding="utf-8"))
                        find_icon_refs_in_xml_json(xobj, child_drawable_ids)
                    except Exception:
                        pass

    for jf, data in patched_xml_files.items():
        jf.write_text(json.dumps(data, ensure_ascii=False, indent=2), encoding="utf-8")

    # Replace any child adaptive-icon foreground/background raster drawables if found
    if child_drawable_ids:
        print(f"[rebrand] Inspecting adaptive child drawables: {[hex(x) for x in child_drawable_ids]}")
        for jf in all_res_files:
            try:
                data = json.loads(jf.read_text(encoding="utf-8"))
            except Exception:
                continue
            entries = data if isinstance(data, list) else (data.get("entries") if isinstance(data, dict) else None)
            if not isinstance(entries, list):
                continue
            for e in entries:
                if not isinstance(e, dict):
                    continue
                eid = parse_res_id(e.get("id"))
                if eid in child_drawable_ids:
                    val = e.get("value") if isinstance(e.get("value"), str) else (e.get("data") if isinstance(e.get("data"), str) else "")
                    if val.lower().endswith((".png", ".webp")):
                        full = root_dir / val
                        if full.exists() and str(full) not in replaced_images:
                            overwrite_image(full, src_icon, pad_adaptive=True)
                            replaced_images.add(str(full))
                            print(f"[rebrand] Replaced adaptive child icon: {val}")

    # Fallback: if APKEditor used string name keys like "ic_launcher" in mipmap*/drawable* paths, also catch obvious launcher icons
    if not replaced_images:
        print("[rebrand] WARNING: No icon matched by res_id — falling back to filename scan")
        for f in root_dir.rglob("*"):
            if f.is_file() and f.suffix.lower() in (".png", ".webp") and "ic_launcher" in f.name.lower():
                overwrite_image(f, src_icon, pad_adaptive=("foreground" in f.name.lower()))
                replaced_images.add(str(f))
                print(f"[rebrand] Fallback replaced: {f.relative_to(root_dir)}")

    print(f"[rebrand] Done! Total label entries={label_updates}, replaced icon files={len(replaced_images)}")


if __name__ == "__main__":
    main()
