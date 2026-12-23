/** @type {import('tailwindcss').Config} */
export default {
  content: ['./index.html', './src/**/*.{js,ts,jsx,tsx}'],
  theme: {
    extend: {
      colors: { ink: '#1c2540', leaf: '#5a68e8', paper: '#edf1fa', mist: '#e6eafa' },
      fontFamily: { sans: ['DM Sans', 'sans-serif'], display: ['Space Grotesk', 'sans-serif'] },
      boxShadow: { soft: '0 16px 48px rgba(29, 48, 37, .07)' }
    }
  },
  plugins: []
}
