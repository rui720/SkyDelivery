package com.sky.util;

import com.sky.entity.Dish;
import com.sky.mapper.DishMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * 套餐组合图生成工具
 * <p>
 * 当员工未上传套餐图片时，自动将套餐中的菜品图片下载并按网格排列拼成一张组合图，
 * 上传至 OSS 后返回相对路径。
 * </p>
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class SetmealImageUtil {

    private final OssUtil ossUtil;
    private final DishMapper dishMapper;

    // 网格中每张菜品图片的尺寸
    private static final int CELL_WIDTH = 300;
    private static final int CELL_HEIGHT = 300;
    // 图片间距
    private static final int PADDING = 12;
    // 网格列数
    private static final int COLS = 2;

    /**
     * 生成套餐组合图并上传至 OSS
     *
     * @param setmealId 套餐 ID（仅用于日志）
     * @param dishIds   套餐中包含的菜品 ID 列表
     * @return OSS 相对路径（如 setmeal/550e8400-e29b-41d4-a716-446655440000.png），
     *         生成失败时返回 null
     */
    public String generateComposite(Long setmealId, List<Long> dishIds) {
        log.info("[SetmealImage] 开始为套餐 {} 生成组合图, 菜品ID: {}", setmealId, dishIds);

        // 0. 参数校验
        if (dishIds == null || dishIds.isEmpty()) {
            log.warn("[SetmealImage] 套餐 {} 的菜品ID列表为空，无法生成组合图", setmealId);
            return null;
        }

        // 1. 获取菜品图片相对路径
        List<Dish> dishes;
        try {
            dishes = dishMapper.selectBatchIds(dishIds);
        } catch (Exception e) {
            log.error("[SetmealImage] 查询菜品信息失败, dishIds={}: {}", dishIds, e.getMessage());
            return null;
        }

        if (dishes == null || dishes.isEmpty()) {
            log.warn("[SetmealImage] 套餐 {} 中的菜品均不存在，无法生成组合图", setmealId);
            return null;
        }

        List<String> imagePaths = dishes.stream()
                .map(Dish::getImage)
                .filter(Objects::nonNull)
                .filter(p -> !p.isEmpty())
                .map(p -> {
                    // 如果是完整 URL（签名 URL），提取相对路径
                    if (p.startsWith("http://") || p.startsWith("https://")) {
                        String key = ossUtil.getKeyFromUrl(p);
                        if (key != null) {
                            log.info("[SetmealImage] 菜品图片为签名URL, 提取相对路径: {} -> {}", p, key);
                            return key;
                        }
                        log.warn("[SetmealImage] 无法从签名URL提取相对路径: {}", p);
                        return null;
                    }
                    return p;
                })
                .filter(Objects::nonNull)
                .toList();

        if (imagePaths.isEmpty()) {
            log.warn("[SetmealImage] 套餐 {} 中的菜品均无有效图片路径，无法生成组合图", setmealId);
            return null;
        }
        log.info("[SetmealImage] 找到 {} 张菜品图片: {}", imagePaths.size(), imagePaths);

        // 2. 下载菜品图片（使用 OSS SDK 直接下载，比 HTTP 签名 URL 更可靠）
        List<BufferedImage> images = new ArrayList<>();
        for (String path : imagePaths) {
            try {
                log.info("[SetmealImage] 正在下载菜品图片: {}", path);
                byte[] imageBytes = ossUtil.downloadBytes(path);
                if (imageBytes == null || imageBytes.length == 0) {
                    log.warn("[SetmealImage] OSS 下载返回空数据: {}", path);
                    continue;
                }
                log.info("[SetmealImage] 下载成功, {} 字节: {}", imageBytes.length, path);

                BufferedImage img = ImageIO.read(new ByteArrayInputStream(imageBytes));
                if (img != null) {
                    images.add(img);
                    log.info("[SetmealImage] 图片解析成功, 尺寸 {}x{}: {}", img.getWidth(), img.getHeight(), path);
                } else {
                    log.warn("[SetmealImage] ImageIO 无法解析图片: {}", path);
                }
            } catch (Exception e) {
                log.warn("[SetmealImage] 下载菜品图片失败: {}, 错误: {}", path, e.getMessage());
            }
        }

        if (images.isEmpty()) {
            log.warn("[SetmealImage] 套餐 {} 的菜品图片均下载失败，无法生成组合图", setmealId);
            return null;
        }
        log.info("[SetmealImage] 成功下载 {}/{} 张菜品图片", images.size(), imagePaths.size());

        // 3. 计算画布尺寸
        int rows = (int) Math.ceil(images.size() / (double) COLS);
        int canvasWidth = COLS * CELL_WIDTH + (COLS - 1) * PADDING;
        int canvasHeight = rows * CELL_HEIGHT + (rows - 1) * PADDING;
        log.debug("[SetmealImage] 画布尺寸: {}x{} ({}行{}列)", canvasWidth, canvasHeight, rows, COLS);

        // 4. 绘制组合图
        BufferedImage composite = new BufferedImage(canvasWidth, canvasHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = composite.createGraphics();
        g.setColor(java.awt.Color.WHITE);
        g.fillRect(0, 0, canvasWidth, canvasHeight);

        for (int i = 0; i < images.size(); i++) {
            int col = i % COLS;
            int row = i / COLS;
            int x = col * (CELL_WIDTH + PADDING);
            int y = row * (CELL_HEIGHT + PADDING);

            BufferedImage scaled = scaleToFit(images.get(i), CELL_WIDTH, CELL_HEIGHT);
            int dx = x + (CELL_WIDTH - scaled.getWidth()) / 2;
            int dy = y + (CELL_HEIGHT - scaled.getHeight()) / 2;
            g.drawImage(scaled, dx, dy, null);
        }
        g.dispose();

        // 5. 上传至 OSS
        try {
            ByteArrayOutputStream baos = new ByteArrayOutputStream();
            boolean written = ImageIO.write(composite, "png", baos);
            if (!written) {
                log.error("[SetmealImage] ImageIO.write 返回 false，PNG writer 不可用");
                return null;
            }
            byte[] data = baos.toByteArray();
            log.info("[SetmealImage] 组合图生成完成, {} 字节, 准备上传", data.length);

            String key = "setmeal/" + UUID.randomUUID() + ".png";
            ossUtil.uploadBytes(data, key);
            log.info("[SetmealImage] 套餐组合图生成并上传成功: {}", key);
            return key;
        } catch (Exception e) {
            log.error("[SetmealImage] 套餐组合图上传失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 将图片等比例缩放至指定尺寸内（保持宽高比）
     */
    private BufferedImage scaleToFit(BufferedImage img, int maxW, int maxH) {
        int w = img.getWidth();
        int h = img.getHeight();
        double scale = Math.min((double) maxW / w, (double) maxH / h);
        int newW = (int) (w * scale);
        int newH = (int) (h * scale);

        Image scaled = img.getScaledInstance(newW, newH, Image.SCALE_SMOOTH);
        BufferedImage buf = new BufferedImage(newW, newH, BufferedImage.TYPE_INT_RGB);
        buf.getGraphics().drawImage(scaled, 0, 0, null);
        return buf;
    }

}