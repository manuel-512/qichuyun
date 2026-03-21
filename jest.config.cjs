/** @type {import('jest').Config} */
module.exports = {
  testEnvironment: 'node',
  modulePathIgnorePatterns: [
    '<rootDir>/nativeplugins/',
    '<rootDir>/apk_verify/',
    '<rootDir>/unpackage/'
  ],
  testMatch: ['**/__tests__/**/*.test.js'],
  moduleNameMapper: {
    '^@/(.*)$': '<rootDir>/$1'
  },
  collectCoverageFrom: [
    'pages/**/*.vue',
    'components/**/*.vue',
    'utils/**/*.js',
    '!**/node_modules/**'
  ]
}
