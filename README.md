# hxwl-61208

Java Spring Boot后端：小型家谱馆家族档案。

## Port

61208

## Run

```bash
mvn spring-boot:run
```

## API

- `GET /health`
- `POST /archives`
- `GET /archives`
- `GET /archives/search`
- `GET /families/{familyName}/tree`
- `PATCH /archives/{id}/verified`
