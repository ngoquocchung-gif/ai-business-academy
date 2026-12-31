"""Chèn các bài từ stdin vào trước bài cuối của một khóa: python3 noi-dung/chen.py <khóa>"""
import sys, os
p = os.path.dirname(os.path.abspath(__file__)) + f'/bai/{sys.argv[1]}.txt'; s = open(p).read(); i = s.rindex('\n# ') + 1
open(p, 'w').write(s[:i] + sys.stdin.read().strip() + '\n\n' + s[i:])
