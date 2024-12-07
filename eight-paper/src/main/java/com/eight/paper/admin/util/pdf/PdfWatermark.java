package com.eight.paper.admin.util.pdf;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.awt.*;

/**
 * @desc: 水印
 * @author: eight
 */
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PdfWatermark {
    /**
     * 水印文字
     */
    private String text;
    /**
     * 水印文字大小
     */
    private int fontsize = PdfCommonConstants.Watermark.FONT_SIZE;
    /**
     * 透明度
     */
    private float opacity = PdfCommonConstants.Watermark.OPACITY;
    /**
     * 水印字体颜色
     */
    private Color fontColor = PdfCommonConstants.Watermark.color;
}
