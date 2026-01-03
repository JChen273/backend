package com.example.backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;
import java.util.Random;

@Service
public class CaptchaService {

    private static final Logger logger = LoggerFactory.getLogger(CaptchaService.class);
    
    @Autowired
    private StringRedisTemplate redisTemplate;

    public String generateCaptcha(String captchaKey) {
        // 生成随机验证码
        String chars = "0123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghjkmnpqrstuvwxyz";
        StringBuilder captcha = new StringBuilder();
        Random random = new Random();
        for (int i = 0; i < 4; i++) {
            captcha.append(chars.charAt(random.nextInt(chars.length())));
        }

        try {
            // 将验证码存储到Redis中，有效期5分钟
            redisTemplate.opsForValue().set(captchaKey, captcha.toString(), 5, TimeUnit.MINUTES);
        } catch (Exception e) {
            logger.error("Unable to connect to Redis: {}", e.getMessage());
            // 在Redis不可用时，可以记录错误或使用备用方案
            // 但这里我们仍返回验证码，让调用方处理错误
        }

        return captcha.toString();
    }

    public boolean validateCaptcha(String captchaKey, String userInputCaptcha) {
        try {
            String storedCaptcha = redisTemplate.opsForValue().get(captchaKey);
            
            if (storedCaptcha == null) {
                return false;
            }

            boolean isValid = storedCaptcha.equalsIgnoreCase(userInputCaptcha);
            
            // 验证后删除验证码，防止重复使用
            if (isValid) {
                redisTemplate.delete(captchaKey);
            }

            return isValid;
        } catch (Exception e) {
            logger.error("Unable to connect to Redis: {}", e.getMessage());
            // Redis连接失败，返回false表示验证失败
            return false;
        }
    }
}