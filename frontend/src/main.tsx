import { StrictMode } from 'react'
import { createRoot } from 'react-dom/client'
import { Home } from './routes/home'
import './global.css'

const container = document.getElementById('root')

if (container === null) {
  throw new Error('O index.html precisa ter um elemento com id "root".')
}

createRoot(container).render(
  <StrictMode>
    <Home />
  </StrictMode>,
)
