"""
消息队列客户端 — 封装消息队列的生产与消费操作。
支持 Kafka/RabbitMQ，根据配置自动选择。
"""
import json
import asyncio
from typing import Callable, Awaitable, Optional
from app.utils.config import settings
from app.utils.logger import logger


class MessageQueueClient:
    """
    消息队列客户端:
    - publish: 向指定 topic 发送消息
    - subscribe: 订阅指定 topic 并注册回调
    - close: 关闭连接
    """

    def __init__(self, broker_url: str = ""):
        self.broker_url = broker_url or settings.mq_broker_url
        self.running = False
        self.consumer_task: Optional[asyncio.Task] = None
        
        # 解析 broker 类型
        if self.broker_url.startswith("kafka://"):
            self.mq_type = "kafka"
            self._init_kafka()
        elif self.broker_url.startswith("amqp://"):
            self.mq_type = "rabbitmq"
            self._init_rabbitmq()
        else:
            logger.warning("未识别的 MQ 类型，使用 Kafka 默认配置")
            self.mq_type = "kafka"
            self._init_kafka()
        
        logger.info("消息队列客户端初始化: type=%s, broker=%s", self.mq_type, self.broker_url)

    def _init_kafka(self):
        """初始化 Kafka 客户端"""
        try:
            from kafka import KafkaProducer, KafkaConsumer
            # 解析 Kafka broker 地址
            bootstrap_servers = self.broker_url.replace("kafka://", "")
            
            self.producer = KafkaProducer(
                bootstrap_servers=[bootstrap_servers],
                value_serializer=lambda v: json.dumps(v, ensure_ascii=False).encode('utf-8')
            )
            logger.info("Kafka Producer 初始化成功")
        except ImportError:
            logger.error("请安装 kafka-python: pip install kafka-python")
            self.producer = None
        except Exception as e:
            logger.error("Kafka 初始化失败: %s", e)
            self.producer = None

    def _init_rabbitmq(self):
        """初始化 RabbitMQ 客户端"""
        try:
            import pika
            # 解析 RabbitMQ 连接参数
            # amqp://user:pass@host:port/vhost
            self.connection_params = pika.URLParameters(self.broker_url)
            logger.info("RabbitMQ 连接参数初始化成功")
        except ImportError:
            logger.error("请安装 pika: pip install pika")
            self.connection_params = None
        except Exception as e:
            logger.error("RabbitMQ 初始化失败: %s", e)
            self.connection_params = None

    async def publish(self, topic: str, message: dict):
        """向指定 topic 发送消息"""
        logger.info("MQ 发送消息: topic=%s, message=%s", topic, message)
        
        if self.mq_type == "kafka" and self.producer:
            try:
                self.producer.send(topic, value=message)
                self.producer.flush()
                logger.info("Kafka 消息发送成功: topic=%s", topic)
            except Exception as e:
                logger.error("Kafka 消息发送失败: %s", e)
        elif self.mq_type == "rabbitmq":
            logger.warning("RabbitMQ publish 暂未实现")
        else:
            logger.warning("MQ 未正确初始化，消息未发送")

    async def subscribe(self, topic: str, callback: Callable[[str, bytes], Awaitable[None]]):
        """订阅指定 topic"""
        logger.info("MQ 订阅 topic: %s", topic)
        
        if self.mq_type == "kafka":
            self.running = True
            self.consumer_task = asyncio.create_task(
                self._kafka_consumer_loop(topic, callback)
            )
        elif self.mq_type == "rabbitmq":
            logger.warning("RabbitMQ subscribe 暂未实现")

    async def _kafka_consumer_loop(self, topic: str, callback: Callable[[str, bytes], Awaitable[None]]):
        """Kafka 消费者循环"""
        try:
            from kafka import KafkaConsumer
            
            bootstrap_servers = self.broker_url.replace("kafka://", "")
            consumer = KafkaConsumer(
                topic,
                bootstrap_servers=[bootstrap_servers],
                auto_offset_reset='latest',
                enable_auto_commit=True,
                group_id='sky-ai-service-group',
                value_deserializer=lambda m: m.decode('utf-8')
            )
            
            logger.info("Kafka Consumer 启动成功: topic=%s", topic)
            
            while self.running:
                try:
                    messages = consumer.poll(timeout_ms=1000)
                    for topic_partition, records in messages.items():
                        for record in records:
                            try:
                                await callback(record.topic, record.value.encode('utf-8'))
                            except Exception as e:
                                logger.error("处理消息失败: %s", e)
                except asyncio.CancelledError:
                    break
                except Exception as e:
                    logger.error("Kafka 消费循环异常: %s", e)
                    await asyncio.sleep(1)
            
            consumer.close()
            logger.info("Kafka Consumer 已关闭")
        except ImportError:
            logger.error("请安装 kafka-python: pip install kafka-python")
        except Exception as e:
            logger.error("Kafka Consumer 启动失败: %s", e)

    async def close(self):
        """关闭连接"""
        logger.info("消息队列客户端关闭中...")
        self.running = False
        
        if self.consumer_task:
            self.consumer_task.cancel()
            try:
                await self.consumer_task
            except asyncio.CancelledError:
                pass
        
        if self.mq_type == "kafka" and self.producer:
            self.producer.close()
        
        logger.info("消息队列客户端已关闭")
