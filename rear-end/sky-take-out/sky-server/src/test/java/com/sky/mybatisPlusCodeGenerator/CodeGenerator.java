package com.sky.mybatisPlusCodeGenerator;

import com.baomidou.mybatisplus.generator.FastAutoGenerator;
import com.baomidou.mybatisplus.generator.config.OutputFile;
import com.baomidou.mybatisplus.generator.config.rules.DateType;
import com.baomidou.mybatisplus.generator.engine.VelocityTemplateEngine;

import java.util.HashMap;
import java.util.Map;

public class CodeGenerator {

    // 项目根目录（自动获取）
    private static final String PROJECT_ROOT = System.getProperty("user.dir");

    // 数据库配置
    private static final String URL = "jdbc:mysql://localhost:3306/sky_take_out";
    private static final String USERNAME = "root";
    private static final String PASSWORD = "123456";

    // 要生成的表名（根据需要修改）
    private static final String[] TABLES = {"employee"};

    public static void main(String[] args) {
        generateSeparately();
    }

    /**
     * 方案一：分步生成（推荐）
     * 实体类 → sky-pojo 模块
     * 业务代码 → sky-server 模块
     */
    public static void generateSeparately() {
        // 第一步：生成实体类到 sky-pojo 模块
//        generateEntityOnly();

        // 第二步：生成 Mapper/Service/Controller/XML 到 sky-server 模块
        generateBusinessOnly();

        System.out.println("========================================");
        System.out.println("代码生成完成！");
        System.out.println("实体类位置: " + PROJECT_ROOT + "/sky-pojo/src/main/java/com/sky/pojo/");
        System.out.println("业务代码位置: " + PROJECT_ROOT + "/sky-server/src/main/java/com/sky/");
        System.out.println("XML文件位置: " + PROJECT_ROOT + "/sky-server/src/main/resources/mapper/");
        System.out.println("========================================");
    }

    /**
     * 只生成实体类到 sky-pojo 模块
     */
    private static void generateEntityOnly() {
        FastAutoGenerator.create(URL, USERNAME, PASSWORD)
                // 全局配置
                .globalConfig(builder -> builder
                        .author("yr")
                        .outputDir(PROJECT_ROOT + "/sky-pojo/src/main/java")
                        .dateType(DateType.ONLY_DATE)
                        .commentDate("yyyy-MM-dd")
                )
                // 包配置
                .packageConfig(builder -> builder
                        .parent("com.sky")
                        .entity("entity")  // 只配置 entity 包名
                )
                // 策略配置 - 只生成实体类
                .strategyConfig(builder -> builder
                        .addInclude(TABLES)
                        .addTablePrefix("t_", "tb_")
                        // 只启用实体类生成
                        .entityBuilder()
                        .enableLombok()
                        .enableTableFieldAnnotation()
                        .enableFileOverride()  // 覆盖已有文件
                )
                // 模板配置
                .templateConfig(builder -> builder
                        // 禁用其他所有模板，只生成实体类
                        .disable(
                                com.baomidou.mybatisplus.generator.config.TemplateType.MAPPER,
                                com.baomidou.mybatisplus.generator.config.TemplateType.XML,
                                com.baomidou.mybatisplus.generator.config.TemplateType.SERVICE,
                                com.baomidou.mybatisplus.generator.config.TemplateType.SERVICE_IMPL,
                                com.baomidou.mybatisplus.generator.config.TemplateType.CONTROLLER
                        )
                )
                .templateEngine(new VelocityTemplateEngine())
                .execute();

        System.out.println("✓ 实体类生成完成");
    }

    /**
     * 只生成业务代码到 sky-server 模块（Mapper/Service/Controller/XML）
     */
    private static void generateBusinessOnly() {
        // 配置 XML 输出路径
        Map<OutputFile, String> pathInfo = new HashMap<>();
        pathInfo.put(OutputFile.xml, PROJECT_ROOT + "/sky-server/src/main/resources/mapper");

        FastAutoGenerator.create(URL, USERNAME, PASSWORD)
                // 全局配置
                .globalConfig(builder -> builder
                        .author("yr")
                        .outputDir(PROJECT_ROOT + "/sky-server/src/main/java")
                        .dateType(DateType.ONLY_DATE)
                        .commentDate("yyyy-MM-dd")
                )
                // 包配置
                .packageConfig(builder -> builder
                        .parent("com.sky")
                        .mapper("mapper")
                        .service("service")
                        .serviceImpl("impl")
                        .controller("controller")
                        .pathInfo(pathInfo)  // XML 单独指定路径
                )
                // 策略配置 - 不生成实体类
                .strategyConfig(builder -> builder
                        .addInclude(TABLES)
                        .addTablePrefix("t_", "tb_")
                        // Mapper 策略
                        .mapperBuilder()
                        .enableMapperAnnotation()
                        .enableBaseResultMap()
                        .enableBaseColumnList()
                        .enableFileOverride()
                        // Service 策略
                        .serviceBuilder()
                        .formatServiceFileName("%sService")
                        .formatServiceImplFileName("%sServiceImpl")
                        .enableFileOverride()
                        // Controller 策略
                        .controllerBuilder()
                        .enableRestStyle()
                        .enableHyphenStyle()
                        .enableFileOverride()
                )
                // 模板配置 - 不生成实体类
                .templateConfig(builder -> builder
                        .disable(com.baomidou.mybatisplus.generator.config.TemplateType.ENTITY)
                )
                .templateEngine(new VelocityTemplateEngine())
                .execute();

        System.out.println("✓ Mapper/Service/Controller/XML 生成完成");
    }

    /**
     * 方案二：一次性生成到 sky-server，再手动移动 POJO
     * （适用于表数量较少的情况）
     */
    public static void generateAllToServer() {
        Map<OutputFile, String> pathInfo = new HashMap<>();
        pathInfo.put(OutputFile.xml, PROJECT_ROOT + "/sky-server/src/main/resources/mapper");

        FastAutoGenerator.create(URL, USERNAME, PASSWORD)
                .globalConfig(builder -> builder
                        .author("yr")
                        .outputDir(PROJECT_ROOT + "/sky-server/src/main/java")
                        .dateType(DateType.ONLY_DATE)
                        .commentDate("yyyy-MM-dd")
                )
                .packageConfig(builder -> builder
                        .parent("com.sky")
                        .entity("pojo")
                        .mapper("mapper")
                        .service("service")
                        .serviceImpl("service.impl")
                        .controller("controller")
                        .pathInfo(pathInfo)
                )
                .strategyConfig(builder -> builder
                        .addInclude(TABLES)
                        .addTablePrefix("t_", "tb_")
                        .entityBuilder()
                        .enableLombok()
                        .enableTableFieldAnnotation()
                        .mapperBuilder()
                        .enableMapperAnnotation()
                        .enableBaseResultMap()
                        .enableBaseColumnList()
                        .serviceBuilder()
                        .formatServiceFileName("%sService")
                        .formatServiceImplFileName("%sServiceImpl")
                        .controllerBuilder()
                        .enableRestStyle()
                        .enableHyphenStyle()
                )
                .templateEngine(new VelocityTemplateEngine())
                .execute();

        System.out.println("========================================");
        System.out.println("代码已生成到 sky-server 模块！");
        System.out.println("请手动将 " + PROJECT_ROOT + "/sky-server/src/main/java/com/sky/pojo/ 下的文件");
        System.out.println("移动到 " + PROJECT_ROOT + "/sky-pojo/src/main/java/com/sky/pojo/");
        System.out.println("========================================");
    }
}