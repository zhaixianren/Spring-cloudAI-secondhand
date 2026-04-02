package com.secondhand.service.impl;

import com.secondhand.entity.GoodsImage;
import com.secondhand.mapper.GoodsImageMapper;
import com.secondhand.service.RecommendationService;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 通过 RGB 直方图余弦相似度计算 Top-5 相似商品。
 *
 * 说明：这里先保持与单体一致，仍从本地 `uploads` 读取图片；后续再按你的计划改成对象存储读取。
 */
@Service
public class RecommendationServiceImpl implements RecommendationService {
    private final GoodsImageMapper goodsImageMapper;

    public RecommendationServiceImpl(GoodsImageMapper goodsImageMapper) {
        this.goodsImageMapper = goodsImageMapper;
    }

    @Override
    public List<Integer> recommendByImage(byte[] imageBytes) {
        double[] query = extractRgbHistogram(toImage(imageBytes));
        List<GoodsImage> images = goodsImageMapper.selectAll();

        Map<Integer, Double> goodsToBestScore = new HashMap<>();
        for (GoodsImage gi : images) {
            try {
                String url = gi.getImageUrl();
                if (url == null || !url.startsWith("/uploads/")) continue;

                File f = Paths.get("uploads", url.substring("/uploads/".length())).toFile();
                if (!f.exists()) continue;

                BufferedImage bi = ImageIO.read(f);
                double[] hist = extractRgbHistogram(bi);
                double score = cosine(query, hist);
                goodsToBestScore.merge(gi.getGoodsId(), score, Math::max);
            } catch (Exception ignored) {
            }
        }

        return goodsToBestScore.entrySet().stream()
                .sorted((a, b) -> Double.compare(b.getValue(), a.getValue()))
                .limit(5)
                .map(Map.Entry::getKey)
                .collect(Collectors.toList());
    }

    private static BufferedImage toImage(byte[] bytes) {
        try {
            return ImageIO.read(new java.io.ByteArrayInputStream(bytes));
        } catch (Exception e) {
            return null;
        }
    }

    private static double[] extractRgbHistogram(BufferedImage img) {
        if (img == null) return new double[256 * 3];

        int w = img.getWidth();
        int h = img.getHeight();
        int[] r = new int[256];
        int[] g = new int[256];
        int[] b = new int[256];

        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int rgb = img.getRGB(x, y);
                int rr = (rgb >> 16) & 0xFF;
                int gg = (rgb >> 8) & 0xFF;
                int bb = (rgb) & 0xFF;
                r[rr]++;
                g[gg]++;
                b[bb]++;
            }
        }

        double[] vec = new double[256 * 3];
        for (int i = 0; i < 256; i++) {
            vec[i] = r[i];
            vec[256 + i] = g[i];
            vec[512 + i] = b[i];
        }

        double norm = 0.0;
        for (double v : vec) norm += v * v;
        norm = Math.sqrt(norm);
        if (norm > 0) {
            for (int i = 0; i < vec.length; i++) vec[i] /= norm;
        }

        return vec;
    }

    private static double cosine(double[] a, double[] b) {
        double dot = 0, na = 0, nb = 0;
        int n = Math.min(a.length, b.length);
        for (int i = 0; i < n; i++) {
            dot += a[i] * b[i];
            na += a[i] * a[i];
            nb += b[i] * b[i];
        }
        if (na == 0 || nb == 0) return 0;
        return dot / (Math.sqrt(na) * Math.sqrt(nb));
    }
}

