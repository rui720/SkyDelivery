package com.sky.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.sky.constant.OrderStatus;
import com.sky.entity.Order;
import com.sky.entity.OrderDetail;
import com.sky.entity.Rider;
import com.sky.entity.DeliveryException;
import com.sky.entity.AddressBook;
import com.sky.mapper.DeliveryExceptionMapper;
import com.sky.mapper.OrderDetailMapper;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.RiderMapper;
import com.sky.mapper.AddressBookMapper;
import com.sky.service.RiderService;
import com.sky.vo.rider.RiderInfoVO;
import com.sky.vo.rider.RiderOrderDetailVO;
import com.sky.vo.rider.RiderOrderVO;
import com.sky.vo.rider.RiderStatVO;
import org.springframework.beans.BeanUtils;
import com.sky.websocket.OrderWebSocketHandler;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.stream.Collectors;
import com.sky.exception.BusinessException;
import com.sky.service.OssImageService;
import org.springframework.security.crypto.password.PasswordEncoder;

/**
 * 骑手服务实现
 * <p>
 * 实现骑手信息管理、在线状态管理、配送流程控制（接单/取餐/送达）、
 * 统计数据、收入查看及异常上报等功能。
 * </p>
 */
@Service
public class RiderServiceImpl extends ServiceImpl<RiderMapper, Rider> implements RiderService {

    @Autowired
    private OrderMapper orderMapper;

    @Autowired
    private OrderDetailMapper orderDetailMapper;

    @Autowired
    private OrderWebSocketHandler webSocketHandler;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private AddressBookMapper addressBookMapper;

    @Autowired
    private OssImageService ossImageService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Override
    public void createRider(String username, String name, String phone, String password, String sex, String idNumber) {
        // 检查用户名是否已存在
        long count = this.lambdaQuery().eq(Rider::getUsername, username).count();
        if (count > 0) {
            throw new BusinessException("该用户名已被使用");
        }
        // 检查手机号是否已存在
        count = this.lambdaQuery().eq(Rider::getPhone, phone).count();
        if (count > 0) {
            throw new BusinessException("该手机号已被注册");
        }

        Rider rider = new Rider();
        rider.setUsername(username);
        rider.setName(name);
        rider.setPhone(phone);
        rider.setPassword(passwordEncoder.encode(password));
        rider.setSex(sex);
        rider.setIdNumber(idNumber);
        rider.setStatus(0);
        rider.setCreateTime(LocalDateTime.now());
        this.save(rider);
    }

    @Override
    public void updateRider(Long id, String username, String name, String phone, String password, String sex, String idNumber) {
        Rider rider = this.getById(id);
        if (rider == null) throw new BusinessException("骑手不存在");

        // 检查用户名是否与其他骑手冲突
        if (username != null && !username.equals(rider.getUsername())) {
            long count = this.lambdaQuery().eq(Rider::getUsername, username).ne(Rider::getId, id).count();
            if (count > 0) {
                throw new BusinessException("该用户名已被其他骑手使用");
            }
            rider.setUsername(username);
        }
        // 检查手机号是否与其他骑手冲突
        if (phone != null && !phone.equals(rider.getPhone())) {
            long count = this.lambdaQuery().eq(Rider::getPhone, phone).ne(Rider::getId, id).count();
            if (count > 0) {
                throw new BusinessException("该手机号已被其他骑手使用");
            }
            rider.setPhone(phone);
        }
        if (name != null) rider.setName(name);
        if (password != null && !password.isEmpty()) {
            rider.setPassword(passwordEncoder.encode(password));
        }
        if (sex != null) rider.setSex(sex);
        if (idNumber != null) rider.setIdNumber(idNumber);
        this.updateById(rider);
    }

    @Override
    public void deleteRider(Long id) {
        Rider rider = this.getById(id);
        if (rider == null) throw new BusinessException("骑手不存在");
        if (rider.getStatus() != null && rider.getStatus() == 2) {
            throw new BusinessException("该骑手正在配送中，无法删除");
        }
        this.removeById(id);
    }

    @Override
    public RiderInfoVO getRiderInfo(Long riderId) {
        Rider rider = this.getById(riderId);
        if (rider == null) throw new BusinessException("骑手不存在");
        RiderInfoVO vo = new RiderInfoVO();
        BeanUtils.copyProperties(rider, vo);
        String[] statusTexts = {"离线", "在线", "配送中"};
        vo.setStatusText(rider.getStatus() != null && rider.getStatus() >= 0 && rider.getStatus() < statusTexts.length ? statusTexts[rider.getStatus()] : "未知");
        return vo;
    }

    @Override
    @Transactional
    public void updateRiderStatus(Long riderId, Integer status) {
        Rider rider = this.getById(riderId);
        if (rider == null) throw new BusinessException("骑手不存在");
        rider.setStatus(status);
        this.updateById(rider);
    }

    @Override
    public RiderStatVO getRiderStat(Long riderId) {
        RiderStatVO stat = new RiderStatVO();

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        LocalDateTime todayEnd = LocalDate.now().atTime(LocalTime.MAX);

        LambdaQueryWrapper<Order> todayWrapper = new LambdaQueryWrapper<>();
        todayWrapper.eq(Order::getRiderId, riderId)
                .ge(Order::getOrderTime, todayStart)
                .le(Order::getOrderTime, todayEnd);
        stat.setTodayOrders((int) orderMapper.selectCount(todayWrapper).intValue());

        LambdaQueryWrapper<Order> deliveringWrapper = new LambdaQueryWrapper<>();
        deliveringWrapper.eq(Order::getRiderId, riderId)
                .eq(Order::getDeliveryStatus, 1);
        stat.setDeliveringOrders((int) orderMapper.selectCount(deliveringWrapper).intValue());

        LambdaQueryWrapper<Order> completedWrapper = new LambdaQueryWrapper<>();
        completedWrapper.eq(Order::getRiderId, riderId)
                .eq(Order::getDeliveryStatus, 2)
                .ge(Order::getOrderTime, todayStart)
                .le(Order::getOrderTime, todayEnd);
        stat.setCompletedOrders((int) orderMapper.selectCount(completedWrapper).intValue());

        return stat;
    }

    @Override
    public Page<RiderOrderVO> getAvailableOrders(Integer page, Integer pageSize) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getStatus, OrderStatus.PICKUP.getCode())
                .isNull(Order::getRiderId)
                .orderByAsc(Order::getOrderTime);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = orderMapper.selectPage(orderPage, wrapper);

        Page<RiderOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return result;
    }

    @Override
    public Page<RiderOrderVO> getMyOrders(Long riderId, Integer page, Integer pageSize, Integer deliveryStatus) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getRiderId, riderId);
        if (deliveryStatus != null) {
            wrapper.eq(Order::getDeliveryStatus, deliveryStatus);
        }
        wrapper.orderByDesc(Order::getOrderTime);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = orderMapper.selectPage(orderPage, wrapper);

        Page<RiderOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream().map(this::toVO).collect(Collectors.toList()));
        return result;
    }

    @Override
    public RiderOrderVO getOrderDetail(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        return toVO(order);
    }

    @Override
    @Transactional
    public void acceptOrder(Long riderId, Long orderId) {
        String lockKey = "order:grab:" + orderId;
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, riderId.toString(), 5, TimeUnit.SECONDS);
        if (Boolean.FALSE.equals(locked)) {
            throw new BusinessException("订单正在被其他骑手抢单，请稍后重试");
        }
        try {
            // 加锁后再次检查，防止上一个锁持有者已接单
            Order order = orderMapper.selectById(orderId);
            if (order == null) throw new BusinessException("订单不存在");
            if (order.getRiderId() != null) throw new BusinessException("该订单已被其他骑手接单");
            if (!OrderStatus.PICKUP.getCode().equals(order.getStatus())) throw new BusinessException("该订单状态不可接单");

            Rider rider = this.getById(riderId);

            order.setRiderId(riderId);
            order.setDeliveryStatus(1);
            order.setPickupTime(LocalDateTime.now());
            order.setStatus(OrderStatus.DELIVERING.getCode());
            orderMapper.updateById(order);

            if (rider != null) {
                rider.setStatus(2);
                this.updateById(rider);
            }

            webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                    "orderId", orderId,
                    "status", OrderStatus.DELIVERING.getCode(),
                    "statusText", "骑手已接单",
                    "riderName", rider != null ? rider.getName() : "",
                    "riderPhone", rider != null ? rider.getPhone() : ""
            ));
        } finally {
            String lockValue = (String) redisTemplate.opsForValue().get(lockKey);
            if (riderId.toString().equals(lockValue)) {
                redisTemplate.delete(lockKey);
            }
        }
    }

    @Override
    @Transactional
    public void pickupOrder(Long riderId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (!riderId.equals(order.getRiderId())) throw new BusinessException("无权操作此订单");

        order.setPickupTime(LocalDateTime.now());
        orderMapper.updateById(order);
    }

    @Override
    @Transactional
    public void deliverOrder(Long riderId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (!riderId.equals(order.getRiderId())) throw new BusinessException("无权操作此订单");

        order.setDeliveryStatus(1);
        orderMapper.updateById(order);
    }

    @Override
    @Transactional
    public void completeOrder(Long riderId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (!riderId.equals(order.getRiderId())) throw new BusinessException("无权操作此订单");

        order.setDeliveryStatus(2);
        order.setActualDeliveryTime(LocalDateTime.now());
        order.setStatus(OrderStatus.COMPLETED.getCode());
        orderMapper.updateById(order);

        LambdaQueryWrapper<Order> deliveringWrapper = new LambdaQueryWrapper<>();
        deliveringWrapper.eq(Order::getRiderId, riderId)
                .eq(Order::getDeliveryStatus, 1);
        long deliveringCount = orderMapper.selectCount(deliveringWrapper);

        if (deliveringCount == 0) {
            Rider rider = this.getById(riderId);
            if (rider != null) {
                rider.setStatus(1);
                this.updateById(rider);
            }
        }

        webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", OrderStatus.COMPLETED.getCode(),
                "statusText", "订单已送达"
        ));
    }

    private RiderOrderVO toVO(Order order) {
        RiderOrderVO vo = new RiderOrderVO();
        BeanUtils.copyProperties(order, vo);

        OrderStatus statusEnum = OrderStatus.fromCode(order.getStatus());
        vo.setStatusText(statusEnum != null ? statusEnum.getDesc() : "未知");

        String[] deliveryStatusTexts = {"待配送", "配送中", "已送达"};
        vo.setDeliveryStatusText(order.getDeliveryStatus() != null && order.getDeliveryStatus() >= 0 && order.getDeliveryStatus() < deliveryStatusTexts.length
                ? deliveryStatusTexts[order.getDeliveryStatus()] : "未知");

        if (order.getAddressBookId() != null) {
            AddressBook addressBook = addressBookMapper.selectById(order.getAddressBookId());
            if (addressBook != null) {
                vo.setUserLongitude(addressBook.getLongitude());
                vo.setUserLatitude(addressBook.getLatitude());
            }
        }

        LambdaQueryWrapper<OrderDetail> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(OrderDetail::getOrderId, order.getId());
        List<OrderDetail> details = orderDetailMapper.selectList(wrapper);
        vo.setDetails(details.stream().map(d -> {
            RiderOrderDetailVO detailVO = new RiderOrderDetailVO();
            BeanUtils.copyProperties(d, detailVO);
            detailVO.setImage(ossImageService.convertUrl(d.getImage()));
            return detailVO;
        }).collect(Collectors.toList()));

        return vo;
    }

    @Override
    public void updateLocation(Long riderId, Double lng, Double lat) {
        String key = "rider:location:" + riderId;
        redisTemplate.opsForHash().put(key, "lng", lng.toString());
        redisTemplate.opsForHash().put(key, "lat", lat.toString());
        redisTemplate.opsForHash().put(key, "updateTime", String.valueOf(System.currentTimeMillis()));
        redisTemplate.expire(key, 5, java.util.concurrent.TimeUnit.MINUTES);

        webSocketHandler.sendRiderLocationUpdate(riderId, lng, lat);
    }

    @Override
    public Map<String, Object> getRiderLocationByOrderId(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (order.getRiderId() == null) throw new BusinessException("该订单暂无骑手接单");

        String key = "rider:location:" + order.getRiderId();
        Object lng = redisTemplate.opsForHash().get(key, "lng");
        Object lat = redisTemplate.opsForHash().get(key, "lat");
        Object updateTime = redisTemplate.opsForHash().get(key, "updateTime");

        if (lng == null || lat == null) {
            return Map.of("hasLocation", false, "riderId", order.getRiderId());
        }

        double riderLng = Double.parseDouble(lng.toString());
        double riderLat = Double.parseDouble(lat.toString());
        long updateTs = updateTime != null ? Long.parseLong(updateTime.toString()) : 0;

        // 计算骑手到用户的距离和预计时间
        double distance = 0.0;  // 公里
        int estimatedMinutes = 0;  // 分钟

        if (order.getAddressBookId() != null) {
            AddressBook addr = addressBookMapper.selectById(order.getAddressBookId());
            if (addr != null && addr.getLongitude() != null && addr.getLatitude() != null) {
                distance = haversineDistance(riderLat, riderLng,
                        addr.getLatitude(), addr.getLongitude());
                // 平均骑行速度 20km/h → 每分钟约 0.33km
                estimatedMinutes = (int) Math.ceil(distance / 0.33);
                if (estimatedMinutes < 1) estimatedMinutes = 1;
            }
        }

        Map<String, Object> result = new HashMap<>();
        result.put("hasLocation", true);
        result.put("riderId", order.getRiderId());
        result.put("lng", riderLng);
        result.put("lat", riderLat);
        result.put("updateTime", updateTs);
        result.put("distance", Math.round(distance * 100) / 100.0);  // 保留2位小数
        result.put("estimatedMinutes", estimatedMinutes);
        return result;
    }

    /**
     * Haversine 公式计算两个经纬度坐标之间的距离 (单位: 公里)
     */
    private double haversineDistance(double lat1, double lng1, double lat2, double lng2) {
        final double R = 6371.0;  // 地球半径 (km)
        double dLat = Math.toRadians(lat2 - lat1);
        double dLng = Math.toRadians(lng2 - lng1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
                * Math.sin(dLng / 2) * Math.sin(dLng / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return R * c;
    }

    @Autowired
    private DeliveryExceptionMapper deliveryExceptionMapper;

    @Override
    public Map<String, Object> getUserDeliveryLocation(Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");

        if (order.getAddressBookId() == null) {
            return Map.of("hasLocation", false);
        }

        AddressBook addressBook = addressBookMapper.selectById(order.getAddressBookId());
        if (addressBook == null || addressBook.getLongitude() == null || addressBook.getLatitude() == null) {
            return Map.of("hasLocation", false);
        }

        return Map.of(
                "hasLocation", true,
                "longitude", addressBook.getLongitude(),
                "latitude", addressBook.getLatitude(),
                "address", order.getAddress()
        );
    }

    @Override
    public Map<String, Object> getRiderIncome(Long riderId) {
        java.math.BigDecimal deliveryFee = new java.math.BigDecimal("5.00");

        List<Order> completedOrders = orderMapper.selectList(new LambdaQueryWrapper<Order>()
                .eq(Order::getRiderId, riderId)
                .eq(Order::getStatus, 5));

        java.math.BigDecimal totalIncome = completedOrders.stream()
                .map(o -> deliveryFee)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        LocalDateTime todayStart = LocalDate.now().atStartOfDay();
        java.math.BigDecimal todayIncome = completedOrders.stream()
                .filter(o -> o.getActualDeliveryTime() != null && o.getActualDeliveryTime().isAfter(todayStart))
                .map(o -> deliveryFee)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        LocalDateTime weekStart = LocalDate.now().minusDays(6).atStartOfDay();
        java.math.BigDecimal weekIncome = completedOrders.stream()
                .filter(o -> o.getActualDeliveryTime() != null && o.getActualDeliveryTime().isAfter(weekStart))
                .map(o -> deliveryFee)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        LocalDateTime monthStart = LocalDate.now().withDayOfMonth(1).atStartOfDay();
        java.math.BigDecimal monthIncome = completedOrders.stream()
                .filter(o -> o.getActualDeliveryTime() != null && o.getActualDeliveryTime().isAfter(monthStart))
                .map(o -> deliveryFee)
                .reduce(java.math.BigDecimal.ZERO, java.math.BigDecimal::add);

        Map<String, Object> result = new HashMap<>();
        result.put("todayIncome", todayIncome);
        result.put("weekIncome", weekIncome);
        result.put("monthIncome", monthIncome);
        result.put("totalIncome", totalIncome);
        result.put("availableBalance", totalIncome);
        result.put("todayOrders", completedOrders.stream()
                .filter(o -> o.getActualDeliveryTime() != null && o.getActualDeliveryTime().isAfter(todayStart))
                .count());
        return result;
    }

    @Override
    public void reportException(Long riderId, Long orderId, Integer type, String description, String images) {
        DeliveryException exception = new DeliveryException();
        exception.setRiderId(riderId);
        exception.setOrderId(orderId);
        exception.setType(type);
        exception.setDescription(description);
        exception.setImages(images);
        exception.setStatus(0);
        exception.setCreateTime(LocalDateTime.now());
        deliveryExceptionMapper.insert(exception);
    }

    // ==================== 退款取货 ====================

    @Override
    public Page<RiderOrderVO> getRefundPickupOrders(Integer page, Integer pageSize) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getRefundType, 1)
                .eq(Order::getRefundPickupStatus, 0)
                .isNull(Order::getRefundPickupRiderId)
                .orderByAsc(Order::getOrderTime);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = orderMapper.selectPage(orderPage, wrapper);

        Page<RiderOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream().map(this::toRefundPickupVO).collect(Collectors.toList()));
        return result;
    }

    @Override
    public Page<RiderOrderVO> getMyRefundPickupOrders(Long riderId, Integer page, Integer pageSize) {
        LambdaQueryWrapper<Order> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Order::getRefundPickupRiderId, riderId)
                .eq(Order::getRefundType, 1)
                .in(Order::getRefundPickupStatus, 1, 2)
                .orderByDesc(Order::getOrderTime);

        Page<Order> orderPage = new Page<>(page, pageSize);
        orderPage = orderMapper.selectPage(orderPage, wrapper);

        Page<RiderOrderVO> result = new Page<>(orderPage.getCurrent(), orderPage.getSize(), orderPage.getTotal());
        result.setRecords(orderPage.getRecords().stream().map(this::toRefundPickupVO).collect(Collectors.toList()));
        return result;
    }

    @Override
    @Transactional
    public void acceptRefundPickup(Long riderId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (order.getRefundType() == null || order.getRefundType() != 1) {
            throw new BusinessException("该订单不是退款取货订单");
        }
        if (order.getRefundPickupRiderId() != null) {
            throw new BusinessException("该退款取货已被其他骑手接单");
        }
        if (order.getRefundPickupStatus() == null || order.getRefundPickupStatus() != 0) {
            throw new BusinessException("该退款取货订单状态异常");
        }

        Rider rider = this.getById(riderId);
        order.setRefundPickupRiderId(riderId);
        order.setRefundPickupStatus(1); // 骑手已接单
        orderMapper.updateById(order);

        if (rider != null) {
            rider.setStatus(2);
            this.updateById(rider);
        }

        webSocketHandler.sendRefundPickupStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "riderId", riderId,
                "riderName", rider != null ? rider.getName() : "",
                "riderPhone", rider != null ? rider.getPhone() : "",
                "status", 1,
                "statusText", "骑手已接单，正在前往取货"
        ));
    }

    @Override
    @Transactional
    public void pickupRefundOrder(Long riderId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (!riderId.equals(order.getRefundPickupRiderId())) throw new BusinessException("无权操作此订单");
        if (order.getRefundPickupStatus() == null || order.getRefundPickupStatus() != 1) {
            throw new BusinessException("订单状态异常，无法确认取货");
        }

        order.setRefundPickupStatus(2); // 骑手已取货
        orderMapper.updateById(order);

        webSocketHandler.sendRefundPickupStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "riderId", riderId,
                "status", 2,
                "statusText", "骑手已取货，正在送回商家"
        ));
    }

    @Override
    @Transactional
    public void completeRefundPickup(Long riderId, Long orderId) {
        Order order = orderMapper.selectById(orderId);
        if (order == null) throw new BusinessException("订单不存在");
        if (!riderId.equals(order.getRefundPickupRiderId())) throw new BusinessException("无权操作此订单");
        if (order.getRefundPickupStatus() == null || order.getRefundPickupStatus() != 2) {
            throw new BusinessException("订单状态异常，无法完成取货");
        }

        order.setRefundPickupStatus(3); // 商家确认收货
        order.setRefundStatus(1); // 退款完成
        order.setStatus(OrderStatus.CANCELLED.getCode());
        order.setRefundCompletedTime(LocalDateTime.now());
        orderMapper.updateById(order);

        // 骑手空闲状态恢复
        LambdaQueryWrapper<Order> refundWrapper = new LambdaQueryWrapper<>();
        refundWrapper.eq(Order::getRefundPickupRiderId, riderId)
                .in(Order::getRefundPickupStatus, 1, 2);
        long activeCount = orderMapper.selectCount(refundWrapper);

        LambdaQueryWrapper<Order> deliveryWrapper = new LambdaQueryWrapper<>();
        deliveryWrapper.eq(Order::getRiderId, riderId)
                .eq(Order::getDeliveryStatus, 1);
        long deliveringCount = orderMapper.selectCount(deliveryWrapper);

        if (activeCount == 0 && deliveringCount == 0) {
            Rider rider = this.getById(riderId);
            if (rider != null) {
                rider.setStatus(1);
                this.updateById(rider);
            }
        }

        webSocketHandler.sendOrderStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", OrderStatus.CANCELLED.getCode(),
                "statusText", "退款已完成（商品已回收）",
                "refundStatus", 1
        ));

        // 通知管理员退款已完成
        webSocketHandler.sendRefundPickupStatusChange(order.getUserId(), Map.of(
                "orderId", orderId,
                "status", 3,
                "statusText", "商品已回收，退款完成"
        ));
    }

    private RiderOrderVO toRefundPickupVO(Order order) {
        RiderOrderVO vo = toVO(order);
        vo.setRefundPickupStatus(order.getRefundPickupStatus());
        vo.setRefundPickupRiderId(order.getRefundPickupRiderId());
        vo.setRefundReason(order.getRefundReason());
        return vo;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void updateRiderProfile(Long riderId, Map<String, String> params) {
        Rider rider = this.getById(riderId);
        if (rider == null) throw new BusinessException("骑手不存在");

        if (params.containsKey("name")) rider.setName(params.get("name"));
        if (params.containsKey("phone")) rider.setPhone(params.get("phone"));
        if (params.containsKey("sex")) rider.setSex(params.get("sex"));
        if (params.containsKey("avatar")) rider.setAvatar(params.get("avatar"));
        if (params.containsKey("password") && !params.get("password").isEmpty()) {
            rider.setPassword(passwordEncoder.encode(params.get("password")));
        }

        this.updateById(rider);
    }

    @Override
    public void withdraw(Long riderId, java.math.BigDecimal amount) {
        if (amount.compareTo(java.math.BigDecimal.ZERO) <= 0) {
            throw new BusinessException("提现金额必须大于0");
        }
        Map<String, Object> income = getRiderIncome(riderId);
        java.math.BigDecimal available = (java.math.BigDecimal) income.get("availableBalance");
        if (amount.compareTo(available) > 0) {
            throw new BusinessException("提现金额不能超过可用余额");
        }
    }

    @Override
    public void saveOrUpdateByExcel(String username, String name, String phone, String sex) {
        Rider existing = this.lambdaQuery().eq(Rider::getUsername, username).one();
        if (existing != null) {
            existing.setName(name);
            if (!phone.isEmpty()) existing.setPhone(phone);
            if (!sex.isEmpty()) existing.setSex(sex);
            this.updateById(existing);
        } else {
            Rider rider = new Rider();
            rider.setUsername(username);
            rider.setName(name);
            rider.setPhone(phone.isEmpty() ? "13800000000" : phone);
            rider.setPassword(passwordEncoder.encode("123456"));
            rider.setStatus(0);
            this.save(rider);
        }
    }
}
