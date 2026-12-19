# ecom-microservices
Building e-commerce application using spring boot and microservices, using apache kafka, rabbitMQ, Docker and kubernates while building application 

IMPORTANT STEPS WHILE CONFIGURING APPLICATION
==============================================
configure {.env} file into Intellij environment variable in Edit configurations (i.e setting Environment Variable)

Install docker desktop and run containers to connect to postgresql database

Install mongo server & mongoDB compass softwares in  local to work with mongoDB

RabbitMQ is run on the docker container where rabbitMQ image is taken from remote repository

While configuring Ratelimiter at Gateway level, setup Redis in docker (docker run -d --name redis -p 6379:6379 redis:latest)

Moved RabbitMQ to cloud, used CLOUDAMQP cloud service (Open Source)

================================================
Run below docker commands to work with KAFKA

docker run -d \
--name zookeeper \
-p 2181:2181 \
-e ZOOKEEPER_CLIENT_PORT=2181 \
-e ZOOKEEPER_TICK_TIME=2000 \
confluentinc/cp-zookeeper:7.5.0


docker run -d \
--name kafka \
-p 9092:9092 \
-e KAFKA_BROKER_ID=1 \
-e KAFKA_ZOOKEEPER_CONNECT=zookeeper:2181 \
-e KAFKA_ADVERTISED_LISTENERS=PLAINTEXT://localhost:9092 \
-e KAFKA_OFFSETS_TOPIC_REPLICATION_FACTOR=1 \
--link zookeeper \
confluentinc/cp-kafka:7.5.0