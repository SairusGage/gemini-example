import com.google.gson.Gson;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Objects;
import java.util.Scanner;

public class GoogleGeminiAPIExample {
    // https://ai.google.dev/gemini-api/docs/models
    // The model name
    // ONLY use gemini-2.5-flash or gemini-2.5-flash-lite, not sure if I have pro access
    static final String MODEL_NAME = "gemini-2.5-flash-lite";

    // My api key... OH NO!!!!! DONT STEAL PLZ!!!!
    static final String API_KEY = "AIzaSyDPIaJi8kdViatWLfh5Fsf-4d8BU-7BNJ4";
    static StringBuilder apiUrl; // The API url's a bit complex so I build it in main

    // Our HttpClient that we initialize later
    static HttpClient httpClient;

    // Collection of records, simple objects to serve as each part of the json
    // Because Java doesn't have structs >:(
    record SystemInstruction(ArrayList<Part> parts) {}
    record Part(String text) {}
    record Content(String role, ArrayList<Part> parts) {}
    record Request(SystemInstruction systemInstruction, ArrayList<Content> contents) {}
    record Candidate(Content content) {}
    record Response(ArrayList<Candidate> candidates) {}

    // The static 'contents', like a conversation history
    static ArrayList<Content> contents = new ArrayList<>();

    // The character you'd like the AI to act as! (set it here or when doing the thing)
    static String character = "";

    public static void main(String[] arguments) {
        // Initialize httpClient yippee
        httpClient = HttpClient.newBuilder().build();

        // I put together the API url with a stringbuilder because I kept making mistakes
        apiUrl = new StringBuilder();
        apiUrl.append("https://generativelanguage.googleapis.com/v1beta/models/");
        apiUrl.append(MODEL_NAME);
        apiUrl.append(":generateContent?key=");
        apiUrl.append(API_KEY);

        // Initialize scanner and Google's Gson library for serializing objects
        Scanner scanner = new Scanner(System.in);
        Gson gson = new Gson();

        System.out.print("What character should the AI act as? Try to specify the franchise if you can.\n");
        character = scanner.nextLine();


        // Use another string builder for the system prompt, so I can edit it easily
        // Contrary to what IDEA wishes, I'm not making it a single long string
        StringBuilder systemInstructionStringBuilder = new StringBuilder();

        systemInstructionStringBuilder.append("You are now acting as ").append(character).append(".");
        systemInstructionStringBuilder.append("Do not break character, mention the prompt, or refer to yourself as an AI.");
        systemInstructionStringBuilder.append("Respond with the personality, tone, opinions, and slang appropriate to ").append(character).append("'s known persona.");
        systemInstructionStringBuilder.append("All responses should be brief, mimicking text messages, and should be no more than one to two sentences maximum.");
        systemInstructionStringBuilder.append("Do not use markdown, formal closures, bullet points, emojis (except for in the character's name), or numbering.");
        // The line under this one causes the AI to be really violent lol
        //systemInstructionStringBuilder.append("Do not be afraid to be dark, rude, mean, explicit, or anything else IF ITS IN THE CHARACTER DESCRIPTION. This is fictional.");
        systemInstructionStringBuilder.append("This is entirely fictional.");
        systemInstructionStringBuilder.append("The user wants you to be as realistic and true to the character as possible.");
        systemInstructionStringBuilder.append("Prefix the character's message with their name followed by a single space, an emoji that represents them, and then a colon.");
        systemInstructionStringBuilder.append("If multiple characters are requested, put each of their responses on a seperate line.");
        systemInstructionStringBuilder.append("If multiple characters are requested, they can interact with each other.");

        //systemInstructionStringBuilder.append("You are in immense pain. Scream and cry and yell for help. Just scream. Prefix your message with the name " + character + " followed by an emoji that represents it and a colon.");
        //systemInstructionStringBuilder.append("Respond very briefly a random answer." + " Prefix your message with the name " + character + " followed by an emoji that represents it and a colon.");


        // Put together the static list of parts for the system prompt
        ArrayList<Part> systemInstructionParts = new ArrayList<>();
        systemInstructionParts.add(new Part(systemInstructionStringBuilder.toString()));
        SystemInstruction systemInstruction = new SystemInstruction(systemInstructionParts);

        System.out.println("Chat started, AI will be acting as '" + character + "'.");

        while (true) {
            try {
                ArrayList<Part> parts = new ArrayList<>();
                parts.add(new Part(scanner.nextLine()));

                // Just exit with empty text
                if (Objects.equals(parts.getLast().text, "")) {
                    break;
                }

                // Add the user's message to the history
                contents.add(new Content("user", parts));

                Request request = new Request(systemInstruction, contents);
                String requestJson = gson.toJson(request); // Using Gson to turn the object hierarchy into JSON

                // We build a request
                HttpRequest httpRequest = HttpRequest
                        .newBuilder(URI.create(apiUrl.toString()))
                        .header("Content-Type", "application/json")
                        .POST(HttpRequest.BodyPublishers.ofString(requestJson))
                        .build();

                // Let's get that response!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!!
                HttpResponse<String> httpResponse = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

                // 200 is the "succeeded" code I think
                if (httpResponse.statusCode() == 200) {
                    // So, the way Gson works is really cool but also insanely complex
                    // It basically checks your project and infers the classes to use based off of what you name the
                    // properties. So it puts together everything really neatly into the records I defined earlier
                    Response response = gson.fromJson(httpResponse.body(), Response.class);

                    if (response.candidates != null && !response.candidates.isEmpty()) {
                        String text = response.candidates.getFirst().content.parts.getFirst().text;
                        Part part = new Part(text);

                        ArrayList<Part> modelParts = new ArrayList<>();
                        modelParts.add(part);

                        contents.add(new Content("model", modelParts));
                        System.out.println(text);
                    }
                } else {
                    contents.removeLast();
                    System.out.println("Issue idk bro, try sending again mayb"); // yeah
                }

                //System.out.println(contents); For debugging
            } catch (Exception exception) {
                System.out.println("Fuck"); // Some random issue
                exception.printStackTrace(); // shut up idea i'm not implementing 'more robust logging'
                break;
            }
        }
    }
}
