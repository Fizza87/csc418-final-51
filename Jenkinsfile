pipeline {
    agent any

    options {
        timestamps()
        disableConcurrentBuilds()
    }

    triggers {
        pollSCM('H/2 * * * *')
    }

    environment {
        REG_NO = 'FA23-BSE-051'
        APP_PORT = '8051'
        CONTAINER_NAME = 'shopcalc-51'
        IMAGE_NAME = 'shopcalc-51'
    }

    stages {
        stage('Build') {
            steps {
                sh 'mvn -B compile'
            }
        }

        stage('Test') {
            steps {
                sh 'mvn -B test'
            }
            post {
                always {
                    junit testResults: 'target/surefire-reports/*.xml', allowEmptyResults: false
                }
            }
        }

        stage('Package') {
            steps {
                sh 'mvn -B package -DskipTests'
                archiveArtifacts artifacts: 'target/shopcalc.jar', fingerprint: true
            }
        }

        stage('Docker Build') {
            steps {
                sh "docker build -t ${IMAGE_NAME}:${BUILD_NUMBER} -t ${IMAGE_NAME}:latest ."
            }
        }

        stage('Approve Deploy') {
            steps {
                timeout(time: 15, unit: 'MINUTES') {
                    input message: "Approve deploying ${IMAGE_NAME}:${BUILD_NUMBER} on port ${APP_PORT}?"
                }
            }
        }

        stage('Deploy') {
            steps {
                sh """
                    docker rm -f ${CONTAINER_NAME} || true
                    docker run -d --name ${CONTAINER_NAME} --restart unless-stopped \
                      -e REG_NO=${REG_NO} \
                      -p ${APP_PORT}:8080 \
                      ${IMAGE_NAME}:${BUILD_NUMBER}
                """
            }
        }

        stage('Smoke Test') {
            steps {
                sh """
                    for i in 1 2 3 4 5 6 7 8 9 10; do
                      if curl -sf http://127.0.0.1:${APP_PORT}/health > /dev/null; then
                        break
                      fi
                      sleep 2
                    done
                    S1=\$(curl -sf http://127.0.0.1:${APP_PORT}/score?x=0 | tr -d '[:space:]')
                    S2=\$(curl -sf http://127.0.0.1:${APP_PORT}/score?x=5 | tr -d '[:space:]')
                    echo "score(0)=\$S1 score(5)=\$S2"
                    test "\$S1" = "12"
                    test "\$S2" = "52"
                """
            }
        }
    }

    post {
        success {
            echo "SUCCESS: ${CONTAINER_NAME} build #${BUILD_NUMBER} deployed and passed smoke tests on port ${APP_PORT}."
        }
        failure {
            echo "FAILURE: ${CONTAINER_NAME} build #${BUILD_NUMBER} failed. Previous running container remains untouched."
        }
        cleanup {
            sh "docker image prune -f || true"
        }
    }
}
