mvn clean package
mkdir -p testing-server/plugins
cp target/hypixel-skyblock-0.1.0-SNAPSHOT.jar testing-server/plugins/
cd testing-server
java -Xms1G -Xmx2G -jar asp-server.jar nogui