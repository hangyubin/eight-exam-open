package com.eight.framework.config;

import java.awt.image.BufferedImage;
import com.google.code.kaptcha.GimpyEngine;

/**
 * 清晰验证码渲染引擎：不做任何扭曲变形，保证数字/算式清晰可读
 *
 * @author eight
 */
public class NoGimpy implements GimpyEngine
{
    @Override
    public BufferedImage getDistortedImage(BufferedImage image)
    {
        return image;
    }
}
