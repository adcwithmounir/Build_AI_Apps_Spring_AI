import { useEffect, useState } from 'react'

const API = 'http://localhost:8080/api/courses'

export default function TeacherPage() {
  const [title, setTitle] = useState('')
  const [text, setText] = useState('')
  const [courses, setCourses] = useState([])
  const [level, setLevel] = useState('STARTING')
  const [explanation, setExplanation] = useState(null)
  const [quiz, setQuiz] = useState(null)
  const [picture, setPicture] = useState(null)
  const [mcpServer, setMcpServer] = useState([])

  useEffect(() => {
    fetch(API).then(response => response.json()).then(setCourses)
    fetch('http://localhost:8080/api/mcp/server').then(response => response.json()).then(setMcpServer)
  }, [])

  async function save() {
    const response = await fetch(API, {
      method: 'POST',
      headers: { 'Content-Type': 'application/json' },
      body: JSON.stringify({ title, text }),
    })
    const course = await response.json()
    setCourses([...courses, course])
    setTitle('')
    setText('')
  }

  async function explain(id) {
    setExplanation({ text: 'Bobby is thinking...' })
    const response = await fetch(`${API}/${id}/explain?level=${level}`, { method: 'POST' })
    setExplanation(await response.json())
  }

  async function makeQuiz(id) {
    setQuiz({ title: 'Bobby is writing the quiz...', questions: [] })
    const response = await fetch(`${API}/${id}/quiz?count=5`, { method: 'POST' })
    setQuiz(await response.json())
  }

  async function illustrate(id) {
    setPicture({ description: 'Bobby is drawing...' })
    const response = await fetch(`${API}/${id}/illustration`, { method: 'POST' })
    setPicture(await response.json())
  }

  return (
    <main>
      <h1>Study with Bobby</h1>

      <h2>Add a course</h2>
      <input value={title} onChange={e => setTitle(e.target.value)} placeholder="Title" />
      <textarea value={text} onChange={e => setText(e.target.value)} placeholder="Paste your course here" rows={8} />
      <button onClick={save}>Save</button>

      <h2>My courses</h2>
      <p className="mcp-tools">Shared with other AI apps, through MCP: {mcpServer.join(', ')}</p>
      <select value={level} onChange={e => setLevel(e.target.value)}>
        <option value="STARTING">Just starting</option>
        <option value="PRACTISING">Practising</option>
        <option value="CONFIDENT">Confident</option>
      </select>
      {courses.map(course => (
        <div key={course.id} className="course">
          {course.title}
          <span className="actions">
            <button onClick={() => explain(course.id)}>Explain</button>
            <button onClick={() => makeQuiz(course.id)}>Quiz</button>
            <button onClick={() => illustrate(course.id)}>Picture</button>
          </span>
        </div>
      ))}

      {explanation && <p className="bobby">{explanation.text}</p>}
      {explanation?.totalTokens && (
        <p className="tokens">
          {explanation.promptTokens} in · {explanation.completionTokens} out · {explanation.totalTokens} tokens · {explanation.model}
        </p>
      )}

      {picture && (
        <figure className="picture">
          {picture.image && <img src={`data:image/png;base64,${picture.image}`} alt="Course picture" />}
          <figcaption>{picture.description}</figcaption>
        </figure>
      )}

      {quiz && (
        <section className="quiz">
          <h2>{quiz.title}</h2>
          {quiz.questions.map((q, i) => (
            <div key={i}>
              <p>{i + 1}. {q.question}</p>
              <ol type="A">
                {q.choices.map((choice, k) => (
                  <li key={k} className={k === q.answer ? 'right' : ''}>{choice}</li>
                ))}
              </ol>
              <p className="why">{q.explanation}</p>
            </div>
          ))}
        </section>
      )}
    </main>
  )
}
