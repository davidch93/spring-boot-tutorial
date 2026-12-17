# Spring Web MVC with Thymeleaf

Spring Boot 4.2 on Java 21: cities and their weather, in an H2 database, with Thymeleaf pages (Bootstrap 4 from
webjars).

| Page                | URL                                       |
|---------------------|-------------------------------------------|
| Home, city list     | `/`, `/city`, `/city/get-all?name=`       |
| Create, edit city   | `/city/create`, `/city/edit/{id}`         |
| Weather list        | `/weather`, `/weather/get-all?cityName=`  |
| Create weather      | `/weather/create`                         |

Lists show five entries per page. Removing a city or a weather entry only marks it as deleted.

## Run

The weather comes from [OpenWeatherMap](https://openweathermap.org/current). Put your key in the environment variable
`OPENWEATHERMAP_APP_ID`; it is not kept in the repository. Without it the application still starts, and only the
weather lookup says that the key is missing.

```sh
export OPENWEATHERMAP_APP_ID=<your key>
mvn -f spring-webmvc-thymeleaf/pom.xml spring-boot:run
```

Then open <http://localhost:8081>.

## Test

The tests call every page and form through the web layer on H2, with OpenWeatherMap stubbed by a local HTTP server.
From the repository root:

```sh
./check
```
