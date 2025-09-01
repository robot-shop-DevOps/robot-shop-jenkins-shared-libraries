package org.robot.shop

class HelperFunctions {

    static String helmCheck() {
        return '''
          if helm version > /dev/null; then
            echo "✅ Helm is installed"
          else
            echo "❌ Helm not installed"
            exit 1
          fi
        '''
    }

    static String awsCliCheck() {
        return '''
          if aws --version > /dev/null; then
            echo "✅ AWS CLI installed"
          else
            echo "❌ AWS CLI missing"
            exit 1
          fi
        '''
    }

    static String dockerCheck() {
        return '''
          if docker --version > /dev/null; then
            echo "✅ Docker installed"
          else
            echo "❌ Docker missing"
            exit 1
          fi
        '''
    }

    static String kindCheck() {
        return '''
          if kind version > /dev/null; then
            echo "✅ Kind installed"
          else
            echo "❌ Kind missing"
            exit 1
          fi
        '''
    }

    static String generateImageTag(String gitCommit) {
        def commitSHA = gitCommit
        def imageTag = commitSHA[0..7]
        
        return imageTag
    }

    static String buildImage(Map docker) {
        def imageName = docker.imageName
        def imageTag  = docker.imageTag
        def ecrUrl    = docker.ecrUrl

        return """
          docker build -t ${imageName} .
          docker tag ${imageName} ${ecrUrl}/robot-shop-pre/${imageName}:${imageTag}
        """
    } 

    static String pushImage(Map docker) {
        def imageName = docker.imageName
        def imageTag  = docker.imageTag
        def ecrUrl    = docker.ecrUrl

        return """
          docker push ${ecrUrl}/robot-shop-pre/${imageName}:${imageTag}
        """
    }

    static String ecrLogin(Map ecr) {
        def region = ecr.region
        def url    = ecr.url

        return """
          aws ecr-public get-login-password \
          --region ${region} | \
          docker login \
          --username AWS \
          --password-stdin ${url}  
        """
    }

    static String findHelmChartPath() {
        def chartPath = sh(script: "find . -type d -name '.chart' -print -quit", returnStdout: true).trim()
        if (!chartPath) {
            error "❌ Error: Helm chart directory not found"
        }

        return chartPath
    }

    static String lintHelmChart(String chartPath) {
        return """
            echo "Using chart path: ${chartPath}"
            cd ${chartPath}
            helm lint
        """
    }

    static void deployHelmChart(Map helm) {
        def chartPath = helm.chartPath
        def release   = helm.release
        def namespace = helm.namespace
        def ecrUrl    = helm.ecrUrl
        def imageName = helm.imageName
        def imageTag  = helm.imageTag

        withCredentials([file(credentialsId: 'jenkins-kubeconfig', variable: 'KUBECONFIG')]) {
            sh """
                helm upgrade ${release} ${chartPath} \
                  -f "${chartPath}/values.yaml" -f "${chartPath}/values-pre.yaml" \
                  --namespace ${namespace} --install --atomic \
                  --set cart.container.image.repo="${ecrUrl}/robot-shop-pre/${imageName}" \
                  --set cart.container.image.version=${imageTag}
            """
        }
    }

    static void verifyHelmDeployment(Map helm) {
        def namespace       = helm.namespace
        def release         = helm.release

        withCredentials ([file(credentialsId: 'jenkins-kubeconfig', variable: 'KUBECONFIG')]) {
            sh """
                echo "Verifying resources for release: ${release} in namespace: ${namespace}"

                resources=\$(kubectl get all -l app.kubernetes.io/instance=${release} -n ${namespace} \
                    -o jsonpath='{range .items[*]}{.kind}:{.metadata.name}{"\\n"}{end}')

                for r in \$resources; do
                  kind=\$(echo \$r | cut -d: -f1)
                  name=\$(echo \$r | cut -d: -f2)
                  case \$kind in
                    Deployment|StatefulSet|DaemonSet)
                      echo "Checking rollout status for \$kind/\$name ..."
                      kubectl rollout status \$kind/\$name -n ${namespace} || exit 1
                      ;;
                    *)
                      echo "Skipping rollout check for \$kind/\$name"
                      ;;
                  esac
                done

                helm status ${release} -n ${namespace} --output table
            """
        }
    }