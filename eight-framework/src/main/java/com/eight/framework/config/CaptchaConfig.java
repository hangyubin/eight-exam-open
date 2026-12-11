package com.eight.framework.config;

import java.util.Properties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import com.google.code.kaptcha.impl.DefaultKaptcha;
import com.google.code.kaptcha.util.Config;
import static com.google.code.kaptcha.Constants.*;

/**
 * 验证码配置
 * 
 * @author eight
 */
@Configuration
public class CaptchaConfig
{
    @Bean(name = "captchaProducer")
    public DefaultKaptcha getKaptchaBean()
    {
        DefaultKaptcha defaultKaptcha = new DefaultKaptcha();
        Properties properties = new Properties();
        // 无边框，画面干净
        properties.setProperty(KAPTCHA_BORDER, "no");
        // 背景：白色到浅灰蓝渐变，衬托深色文字
        properties.setProperty(KAPTCHA_BACKGROUND_CLR_FROM, "255,255,255");
        properties.setProperty(KAPTCHA_BACKGROUND_CLR_TO, "235,242,247");
        // 验证码文本字符颜色：深灰，高对比
        properties.setProperty(KAPTCHA_TEXTPRODUCER_FONT_COLOR, "51,51,51");
        // 验证码图片宽度
        properties.setProperty(KAPTCHA_IMAGE_WIDTH, "160");
        // 验证码图片高度
        properties.setProperty(KAPTCHA_IMAGE_HEIGHT, "60");
        // 验证码文本字符大小
        properties.setProperty(KAPTCHA_TEXTPRODUCER_FONT_SIZE, "40");
        // KAPTCHA_SESSION_KEY
        properties.setProperty(KAPTCHA_SESSION_CONFIG_KEY, "kaptchaCode");
        // 验证码文本字符长度
        properties.setProperty(KAPTCHA_TEXTPRODUCER_CHAR_LENGTH, "4");
        // 验证码文本字体样式
        properties.setProperty(KAPTCHA_TEXTPRODUCER_FONT_NAMES, "Arial,Courier");
        // 图片样式：不做扭曲，保证清晰可读
        properties.setProperty(KAPTCHA_OBSCURIFICATOR_IMPL, "com.eight.framework.config.NoGimpy");
        Config config = new Config(properties);
        defaultKaptcha.setConfig(config);
        return defaultKaptcha;
    }

    @Bean(name = "captchaProducerMath")
    public DefaultKaptcha getKaptchaBeanMath()
    {
        DefaultKaptcha defaultKaptcha = new DefaultKaptcha();
        Properties properties = new Properties();
        // 无边框，画面干净
        properties.setProperty(KAPTCHA_BORDER, "no");
        // 背景：白色到浅灰蓝渐变，衬托深色文字
        properties.setProperty(KAPTCHA_BACKGROUND_CLR_FROM, "255,255,255");
        properties.setProperty(KAPTCHA_BACKGROUND_CLR_TO, "235,242,247");
        // 验证码文本字符颜色：深灰，高对比
        properties.setProperty(KAPTCHA_TEXTPRODUCER_FONT_COLOR, "51,51,51");
        // 验证码图片宽度
        properties.setProperty(KAPTCHA_IMAGE_WIDTH, "160");
        // 验证码图片高度
        properties.setProperty(KAPTCHA_IMAGE_HEIGHT, "60");
        // 验证码文本字符大小
        properties.setProperty(KAPTCHA_TEXTPRODUCER_FONT_SIZE, "38");
        // KAPTCHA_SESSION_KEY
        properties.setProperty(KAPTCHA_SESSION_CONFIG_KEY, "kaptchaCodeMath");
        // 验证码文本生成器
        properties.setProperty(KAPTCHA_TEXTPRODUCER_IMPL, "com.eight.framework.config.KaptchaTextCreator");
        // 验证码文本字符间距
        properties.setProperty(KAPTCHA_TEXTPRODUCER_CHAR_SPACE, "4");
        // 验证码文本字符长度
        properties.setProperty(KAPTCHA_TEXTPRODUCER_CHAR_LENGTH, "6");
        // 验证码文本字体样式
        properties.setProperty(KAPTCHA_TEXTPRODUCER_FONT_NAMES, "Arial,Courier");
        // 无噪点干扰
        properties.setProperty(KAPTCHA_NOISE_COLOR, "white");
        properties.setProperty(KAPTCHA_NOISE_IMPL, "com.google.code.kaptcha.impl.NoNoise");
        // 图片样式：不做扭曲，保证算式清晰可读
        properties.setProperty(KAPTCHA_OBSCURIFICATOR_IMPL, "com.eight.framework.config.NoGimpy");
        Config config = new Config(properties);
        defaultKaptcha.setConfig(config);
        return defaultKaptcha;
    }
}
