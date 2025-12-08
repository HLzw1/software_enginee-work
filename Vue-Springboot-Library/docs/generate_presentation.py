#!/usr/bin/env python3
"""
生成 PPTX 的脚本（使用 python-pptx）。
将读取同目录下的 `slide_contents.json`，为每页创建标题 + 要点（项目符号），并在右下角添加汇报人姓名。

用法：
  pip install python-pptx
  python docs\generate_presentation.py -o project_presentation.pptx

注意：需要在 Windows PowerShell 中运行上述命令（或在你的 Python 环境中）。
"""
import json
import argparse
from pptx import Presentation
from pptx.util import Inches, Pt
from pptx.dml.color import RGBColor


def make_presentation(slide_file, output_file):
    with open(slide_file, 'r', encoding='utf-8') as f:
        slides = json.load(f)

    prs = Presentation()
    # 使用内置母版：Title and Content
    for i, s in enumerate(slides):
        if i == 0:
            # title slide
            slide = prs.slides.add_slide(prs.slide_layouts[0])
            title = slide.shapes.title
            subtitle = slide.placeholders[1]
            title.text = s.get('title', '')
            subtitle.text = '\n'.join(s.get('bullets', []))
            # 添加汇报人右下
            add_presenter_footer(slide, s.get('presenter', ''))
        else:
            slide = prs.slides.add_slide(prs.slide_layouts[1])
            title = slide.shapes.title
            title.text = s.get('title', '')
            body = slide.shapes.placeholders[1]
            tf = body.text_frame
            bullets = s.get('bullets', [])
            tf.clear()
            if bullets:
                tf.text = bullets[0]
                for b in bullets[1:]:
                    p = tf.add_paragraph()
                    p.text = b
                    p.level = 0
            # footer
            add_presenter_footer(slide, s.get('presenter', ''))

    prs.save(output_file)
    print(f'Presentation written to {output_file}')


def add_presenter_footer(slide, presenter_text):
    # 在右下角添加一个小文本框
    left = Inches(7.0)
    top = Inches(6.7)
    width = Inches(3.0)
    height = Inches(0.5)
    txBox = slide.shapes.add_textbox(left, top, width, height)
    tf = txBox.text_frame
    p = tf.paragraphs[0]
    p.text = presenter_text if presenter_text else ''
    p.font.size = Pt(12)
    p.font.italic = True
    p.font.color.rgb = RGBColor(80, 80, 80)
    p.alignment = 2  # right


if __name__ == '__main__':
    parser = argparse.ArgumentParser()
    parser.add_argument('-s', '--slides', default='docs/slide_contents.json', help='slide json file')
    parser.add_argument('-o', '--output', default='docs/project_presentation.pptx', help='output pptx file')
    args = parser.parse_args()
    make_presentation(args.slides, args.output)
