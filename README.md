# DAI PW2 - Connect 4

Play Connect 4 against another player from the terminal. The server checks every move and makes sure players take turns. The client shows the board in ASCII.

Romain Antunes, Gilles Maendly

## Build

```sh
git clone https://github.com/RomainAntunes/dai_26-27_A_antunes_maendly_pw2.git
cd dai_26-27_A_antunes_maendly_pw2
./mvnw clean package
```

## Run

```sh
java -jar target/dai-pw2.jar server
java -jar target/dai-pw2.jar client --host localhost
```

## Protocol

The application protocol is described in [docs/protocol.md](docs/protocol.md).

The application protocol message are described in [docs/protocol_message.md](docs/protocol_message.md)

## Docker

```sh
docker build -t ghcr.io/romainantunes/dai-pw2:latest .
docker login ghcr.io -u <github-username>
docker push ghcr.io/romainantunes/dai-pw2:latest
```

```sh
docker network create dai-pw2
docker run --rm --network dai-pw2 --name dai-pw2-server ghcr.io/romainantunes/dai-pw2 server
docker run --rm -it --network dai-pw2 ghcr.io/romainantunes/dai-pw2 client --host dai-pw2-server
```

## Dependencies

- picocli: command line options
- Lombok: getters, constructors and builders
- JUnit: tests

The network part only uses the Java standard library.
