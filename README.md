# 🤖 Build AI Apps with Spring AI

Source code of the YouTube series **Build AI Apps with Spring AI** by **ADC with Mounir**.

The whole series builds one app, **Study with Bobby** 🐶📚: a homework-help app where a teacher adds a course,
the app generates content to explain it (summaries, quizzes, exercises), and students chat with **Bobby**, a friendly
AI tutor dog, to get precise answers based on that course. Bobby guides students step by step instead of just
giving them the answer. Each episode follows one section of the official Spring AI reference documentation and adds
one feature to the app, on the Spring Boot side and on the React side.

Viewers are expected to know Spring Boot already: the series goes straight to Spring AI.

## 📚 Episodes

| # | Episode | Code | Status |
|:-:|---|---|:-:|
| 0 | What Is Spring AI | — (no code) | ✅ |
| 1 | Getting Started | [`SpringAI_1_Getting_Started/`](SpringAI_1_Getting_Started) | ✅ |
| 2 | The Chat Client API | [`SpringAI_2_Chat_Client_API/`](SpringAI_2_Chat_Client_API) | ✅ |
| 3 | Advisors | [`SpringAI_3_Advisors/`](SpringAI_3_Advisors) | ✅ |
| 4 | Prompts | [`SpringAI_4_Prompts/`](SpringAI_4_Prompts) | ✅ |
| 5 | Structured Output | [`SpringAI_5_Structured_Output/`](SpringAI_5_Structured_Output) | ✅ |
| 6 | Multimodality | [`SpringAI_6_Multimodality/`](SpringAI_6_Multimodality) | ✅ |
| 7 | Models: Chat, Embeddings and Images | [`SpringAI_7_Models_Chat_Embeddings_And_Images/`](SpringAI_7_Models_Chat_Embeddings_And_Images) | ✅ |
| 8 | Models: Audio, Moderation and Decisions | [`SpringAI_8_Models_Audio_Moderation_And_Decisions/`](SpringAI_8_Models_Audio_Moderation_And_Decisions) | ✅ |
| 9 | Memory | [`SpringAI_9_Memory/`](SpringAI_9_Memory) | ✅ |
| 10 | Tool Calling | [`SpringAI_10_Tool_Calling/`](SpringAI_10_Tool_Calling) | ✅ |
| 11 | MCP Clients | [`SpringAI_11_MCP_Clients/`](SpringAI_11_MCP_Clients) | ✅ |
| 12 | MCP Servers | [`SpringAI_12_MCP_Servers/`](SpringAI_12_MCP_Servers) | ✅ |
| 13 | RAG: Loading Your Documents | [`SpringAI_13_RAG_Loading_Your_Documents/`](SpringAI_13_RAG_Loading_Your_Documents) | ✅ |
| 14 | RAG: Answering from Your Documents | [`SpringAI_14_RAG_Answering_From_Your_Documents/`](SpringAI_14_RAG_Answering_From_Your_Documents) | ✅ |
| 15 | Model Evaluation | [`SpringAI_15_Model_Evaluation/`](SpringAI_15_Model_Evaluation) | ✅ |
| 16 | Observability | [`SpringAI_16_Observability/`](SpringAI_16_Observability) | ✅ |
| 17 | Development-time Services and Testing | [`SpringAI_17_Dev_Services_And_Testing/`](SpringAI_17_Dev_Services_And_Testing) | ✅ |
| 18 | Building Effective Agents | [`SpringAI_18_Building_Effective_Agents/`](SpringAI_18_Building_Effective_Agents) | ✅ |

✅ Available · 🔜 Coming soon

## 🗂️ Layout of an episode

```
SpringAI_N_<Topic>/
  backend/    study-with-bobby: Spring Boot + Spring AI app, as it is at the end of the episode
  frontend/   study-with-bobby: React (Vite) app, as it is at the end of the episode
```

Each folder holds the complete app at the end of that episode, so you can start from any episode.

## ▶️ Run it

Requirements: **Java 25**, Node.js, and API keys for the model providers used in the
episode (**Anthropic** for chat, **OpenAI** for embeddings, images, audio and moderation). Keys are read from
environment variables, never written in the code:

```bash
export ANTHROPIC_API_KEY=...
export OPENAI_API_KEY=...     # from the episodes that need it
export BOBBY_MCP_KEY=...      # from episode 12: the key other apps send to Bobby's MCP server

# episodes 13 to 16: PostgreSQL with pgvector (the vector store and Bobby's session memory)
docker run -it --rm --name postgres -p 5432:5432 \
  -e POSTGRES_USER=postgres -e POSTGRES_PASSWORD=postgres pgvector/pgvector

# from episode 17: nothing to start by hand, only Docker running (backend/compose.yaml starts PostgreSQL and Zipkin)

cd SpringAI_1_Getting_Started/backend
./mvnw spring-boot:run        # http://localhost:8080

cd ../frontend
npm install && npm run dev    # http://localhost:5173
```

## 📖 Based on

The official [Spring AI reference documentation](https://docs.spring.io/spring-ai/reference/) (version 2.1.0).
All explanations, examples and code in this repository and in the videos are original.

## 🎬 The series

YouTube channel: **ADC with Mounir** — playlist *Build AI Apps with Spring AI*.

## 📄 License

[MIT](LICENSE)
