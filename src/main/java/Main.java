import com.hivemq.client.mqtt.datatypes.MqttQos;
import com.hivemq.client.mqtt.mqtt5.Mqtt5BlockingClient;
import com.hivemq.client.mqtt.mqtt5.Mqtt5Client;

import javax.crypto.BadPaddingException;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.NoSuchPaddingException;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import java.security.InvalidAlgorithmParameterException;
import java.security.InvalidKeyException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;
import java.util.Scanner;
import java.util.UUID;

public class Main {
    static String lastMessage = "";

    public static void main(String[] args) throws NoSuchAlgorithmException, InvalidKeySpecException {

        SecretKey aesKey = AESUtil.getKeyFromPassword("password", "salt");
        Scanner in = new Scanner(System.in);
        GCMParameterSpec gcmParameterSpec = new GCMParameterSpec(128, new byte[] {79, -33, 108,114,33,71,19,79,113,-49,-118,72});

        Mqtt5BlockingClient client = Mqtt5Client.builder()
                .identifier(UUID.randomUUID().toString())
                .serverHost("broker.hivemq.com")
                .buildBlocking();

        client.connect();
        client.toAsync().subscribeWith()
                .topicFilter("sensor/data")
                .qos(MqttQos.AT_LEAST_ONCE)
                .callback((msg) -> {

                    try {
                        String a = AESUtil.decrypt("AES/GCM/NoPadding", new String(msg.getPayloadAsBytes()).trim(), aesKey, gcmParameterSpec);
                        if(!lastMessage.equals(a)) System.out.println("\nReceived [ENC]: " + a);
                    } catch (Exception e) {

                    }

                })
                .send();

        while (true) {
            System.out.print("Enter message: ");
            String message = in.nextLine();
            lastMessage = message;
            try {
                String encryptedMessage = AESUtil.encrypt("AES/GCM/NoPadding", message, aesKey, gcmParameterSpec);
                client.publishWith()
                        .topic("sensor/data")
                        .payload(encryptedMessage.getBytes())
                        .send();
                System.out.println("Message sent successfully!");
            } catch (Exception e) {
                System.err.println("Failed to send message: " + e.getMessage());
            }
        }
    }
}
