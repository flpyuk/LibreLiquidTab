"""Update a single, dedicated issue. Never interpret user content as Markdown or commands."""
import html
import json
import os
import subprocess
from pathlib import Path

UPSTREAM = "big-dictator/LiquidTab"
FORK = "flpyuk/LibreLiquidTab"
BOARD = 1


def api(path, *args):
    return json.loads(subprocess.check_output(["gh", "api", path, *args]))


def literal(value):
    text = " ".join(value.split())[:150]
    return "<code>" + html.escape(text).replace("|", "&#124;").replace("@", "&#64;").replace("`", "&#96;") + "</code>"


def issues(repo):
    pages = api(f"repos/{repo}/issues?state=all&sort=updated&per_page=100", "--paginate", "--slurp")
    items = [i for page in pages for i in page if "pull_request" not in i
             and (repo, i["number"]) != (FORK, BOARD)]
    opened = sum(i["state"] == "open" for i in items)
    yield f"## [{repo}](https://github.com/{repo}/issues) · {opened} 未关闭 / {len(items)} 总计"
    yield ""
    yield "| Issue | 状态 | 标题 | 评论 | 更新 (UTC) |"
    yield "|---|---|---|---:|---|"
    for item in sorted(items, key=lambda i: i["state"] != "open"):
        n = item["number"]
        date = item["updated_at"][:16].replace("T", " ")
        yield (f"| [{n}](https://github.com/{repo}/issues/{n}) | {item['state']} | "
               f"{literal(item['title'])} | {item['comments']} | {date} |")
    yield ""


def dashboard():
    baseline = json.loads(Path("upstream.json").read_text())
    release = api(f"repos/{UPSTREAM}/releases/latest")
    head = api(f"repos/{UPSTREAM}/commits/main")["sha"]
    tag = release["tag_name"]
    assets = [a for a in release["assets"] if a["name"].endswith("-source.zip")]
    matches = (tag == baseline["tag"] and len(assets) == 1
               and assets[0].get("digest") == "sha256:" + baseline["sha256"])
    if "GITHUB_OUTPUT" in os.environ:
        with open(os.environ["GITHUB_OUTPUT"], "a") as out:
            print("changed=" + str(not matches).lower(), file=out)
    lines = ["此看板由 Actions 每 3 小时检查。请另开 Issue 报告问题。", "",
             f"- 已导入 {literal(baseline['tag'])} · [最新正式版](https://github.com/{UPSTREAM}/releases/latest) "
             f"{literal(tag)} · " + ("源码摘要一致" if matches else "**待核对源码包**"),
             f"- [上游 main](https://github.com/{UPSTREAM}/commits/main) `{head[:12]}` · "
             + ("已核对" if head == baseline["main"] else "**有新提交待审查**"), ""]
    for repo in (FORK, UPSTREAM):
        lines.extend(issues(repo))
    body = "\n".join(lines).strip()
    if len(body) > 64000:
        body = body[:63500].rsplit("\n", 1)[0] + "\n\n列表过长，请查看两仓库的完整 Issues。"
    return body


if __name__ == "__main__":
    path = f"repos/{FORK}/issues/{BOARD}"
    body = dashboard()
    if api(path)["body"].replace("\r\n", "\n") != body:
        api(path, "-X", "PATCH", "-f", "body=" + body)
        print("Updated dashboard")
    else:
        print("No changes")
